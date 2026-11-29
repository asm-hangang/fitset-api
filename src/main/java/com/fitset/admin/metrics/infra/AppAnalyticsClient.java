package com.fitset.admin.metrics.infra;

import static java.util.stream.Collectors.toMap;

import com.fitset.global.exception.FitsetServerErrorException;
import com.fitset.global.exception.code.ServerErrorCode;
import com.google.auth.oauth2.GoogleCredentials;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class AppAnalyticsClient {

    private static final DateTimeFormatter SUFFIX = DateTimeFormatter.BASIC_ISO_DATE;
    private static final long QUERY_TIMEOUT_MILLIS = 20_000;
    private static final String ENGAGEMENT =
            "(SELECT value.int_value FROM UNNEST(event_params) WHERE key = 'engagement_time_msec')";

    private final RestClient restClient;
    private final @Nullable GoogleCredentials credentials;
    private final AnalyticsProperties properties;

    public AppAnalyticsClient(
            RestClient restClient, @Nullable GoogleCredentials credentials, AnalyticsProperties properties) {
        this.restClient = restClient;
        this.credentials = credentials;
        this.properties = properties;
    }

    public AppUsage fetchUsage(LocalDate startDate, LocalDate endDate, LocalDate previousStartDate) {
        Map<String, String> period = Map.of("since", SUFFIX.format(startDate), "until", SUFFIX.format(endDate));
        Map<String, String> comparison = Map.of(
                "since",
                SUFFIX.format(previousStartDate),
                "start",
                SUFFIX.format(startDate),
                "until",
                SUFFIX.format(endDate));

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<List<AppUsage.Daily>> daily =
                    executor.submit(() -> query(dailySql(), period, AppAnalyticsClient::toDaily));
            Future<List<Map.Entry<String, AppUsage.Total>>> totals =
                    executor.submit(() -> query(totalSql(), comparison, AppAnalyticsClient::toTotal));
            Future<List<AppUsage.Event>> events =
                    executor.submit(() -> query(eventSql(), period, AppAnalyticsClient::toEvent));
            Future<List<AppUsage.Screen>> screens =
                    executor.submit(() -> query(screenSql(), period, AppAnalyticsClient::toScreen));
            Future<List<AppUsage.Version>> versions =
                    executor.submit(() -> query(versionSql(), period, AppAnalyticsClient::toVersion));
            Future<List<AppUsage.Source>> sources =
                    executor.submit(() -> query(sourceSql(), period, AppAnalyticsClient::toSource));
            Future<List<AppUsage.DailyCrash>> crashes =
                    executor.submit(() -> query(crashSql(), period, AppAnalyticsClient::toCrash));
            Future<List<AppUsage.CrashIssue>> issues =
                    executor.submit(() -> query(issueSql(), period, AppAnalyticsClient::toIssue));

            Map<String, AppUsage.Total> totalByPeriod =
                    totals.get().stream().collect(toMap(Map.Entry::getKey, Map.Entry::getValue));
            return new AppUsage(
                    daily.get(),
                    totalByPeriod.getOrDefault("current", AppUsage.Total.EMPTY),
                    totalByPeriod.getOrDefault("previous", AppUsage.Total.EMPTY),
                    events.get(),
                    screens.get(),
                    versions.get(),
                    sources.get(),
                    crashes.get(),
                    issues.get());
        } catch (ExecutionException e) {
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE, e);
        }
    }

    private <T> List<T> query(String sql, Map<String, String> parameters, Function<List<@Nullable String>, T> mapper) {
        QueryResponse response;
        try {
            response = restClient
                    .post()
                    .uri("/projects/{projectId}/queries", properties.projectId())
                    .header("Authorization", "Bearer " + accessToken())
                    .body(QueryRequest.of(sql, parameters, QUERY_TIMEOUT_MILLIS))
                    .retrieve()
                    .body(QueryResponse.class);
        } catch (RestClientException e) {
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE, e);
        }
        if (response == null || !response.jobComplete()) {
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE);
        }
        return response.values().stream().map(mapper).toList();
    }

    private String accessToken() {
        if (credentials == null) {
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE);
        }
        try {
            credentials.refreshIfExpired();
        } catch (IOException e) {
            throw new FitsetServerErrorException(ServerErrorCode.ANALYTICS_UNAVAILABLE, e);
        }
        return credentials.getAccessToken().getTokenValue();
    }

    private String events() {
        return "`%s.%s_*`".formatted(properties.projectId(), properties.eventsTable());
    }

    private String crashlytics() {
        return "`%s.%s`".formatted(properties.projectId(), properties.crashlyticsTable());
    }

    private String dailySql() {
        return """
                SELECT event_date,
                  COUNT(DISTINCT user_pseudo_id),
                  COUNT(DISTINCT IF(event_name = 'first_open', user_pseudo_id, NULL)),
                  COUNTIF(event_name = 'session_start'),
                  COUNT(DISTINCT IF(event_name = 'app_remove', user_pseudo_id, NULL)),
                  DIV(COALESCE(SUM(%s), 0), 1000)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until
                GROUP BY event_date
                ORDER BY event_date"""
                .formatted(ENGAGEMENT, events());
    }

    private String totalSql() {
        return """
                SELECT IF(_TABLE_SUFFIX >= @start, 'current', 'previous'),
                  COUNT(DISTINCT user_pseudo_id),
                  COUNT(DISTINCT IF(event_name = 'first_open', user_pseudo_id, NULL)),
                  COUNTIF(event_name = 'session_start'),
                  COUNT(DISTINCT IF(event_name = 'app_remove', user_pseudo_id, NULL)),
                  DIV(COALESCE(SUM(%s), 0), 1000)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until
                GROUP BY 1"""
                .formatted(ENGAGEMENT, events());
    }

    private String eventSql() {
        return """
                SELECT event_name, COUNT(*), COUNT(DISTINCT user_pseudo_id)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until
                GROUP BY event_name
                ORDER BY 2 DESC"""
                .formatted(events());
    }

    private String screenSql() {
        return """
                SELECT (SELECT value.string_value FROM UNNEST(event_params) WHERE key = 'firebase_screen') AS screen,
                  COUNT(*), COUNT(DISTINCT user_pseudo_id)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until AND event_name = 'screen_view'
                GROUP BY screen
                HAVING screen IS NOT NULL
                ORDER BY 2 DESC
                LIMIT 15"""
                .formatted(events());
    }

    private String versionSql() {
        return """
                SELECT platform, COALESCE(app_info.version, '-'), COUNT(DISTINCT user_pseudo_id)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until
                GROUP BY 1, 2
                ORDER BY 3 DESC"""
                .formatted(events());
    }

    private String sourceSql() {
        return """
                SELECT COALESCE(traffic_source.source, '(direct)'), COALESCE(traffic_source.medium, '(none)'),
                  COUNT(DISTINCT user_pseudo_id)
                FROM %s
                WHERE _TABLE_SUFFIX BETWEEN @since AND @until AND event_name = 'first_open'
                GROUP BY 1, 2
                ORDER BY 3 DESC
                LIMIT 10"""
                .formatted(events());
    }

    private String crashSql() {
        return """
                SELECT FORMAT_DATE('%%Y%%m%%d', DATE(event_timestamp, 'Asia/Seoul')),
                  COUNTIF(is_fatal), COUNTIF(NOT is_fatal), COUNT(DISTINCT installation_uuid)
                FROM %s
                WHERE DATE(event_timestamp, 'Asia/Seoul') BETWEEN PARSE_DATE('%%Y%%m%%d', @since) AND PARSE_DATE('%%Y%%m%%d', @until)
                GROUP BY 1
                ORDER BY 1"""
                .formatted(crashlytics());
    }

    private String issueSql() {
        return """
                SELECT issue_id, ANY_VALUE(issue_title), ANY_VALUE(issue_subtitle), LOGICAL_OR(is_fatal),
                  COUNT(*), COUNT(DISTINCT installation_uuid), MAX(application.display_version),
                  FORMAT_TIMESTAMP('%%Y-%%m-%%dT%%H:%%M:%%SZ', MAX(event_timestamp))
                FROM %s
                WHERE DATE(event_timestamp, 'Asia/Seoul') BETWEEN PARSE_DATE('%%Y%%m%%d', @since) AND PARSE_DATE('%%Y%%m%%d', @until)
                GROUP BY issue_id
                ORDER BY 5 DESC
                LIMIT 10"""
                .formatted(crashlytics());
    }

    private static AppUsage.Daily toDaily(List<@Nullable String> row) {
        return new AppUsage.Daily(
                date(row, 0), number(row, 1), number(row, 2), number(row, 3), number(row, 4), number(row, 5));
    }

    private static Map.Entry<String, AppUsage.Total> toTotal(List<@Nullable String> row) {
        return Map.entry(
                text(row, 0),
                new AppUsage.Total(number(row, 1), number(row, 2), number(row, 3), number(row, 4), number(row, 5)));
    }

    private static AppUsage.Event toEvent(List<@Nullable String> row) {
        return new AppUsage.Event(text(row, 0), number(row, 1), number(row, 2));
    }

    private static AppUsage.Screen toScreen(List<@Nullable String> row) {
        return new AppUsage.Screen(text(row, 0), number(row, 1), number(row, 2));
    }

    private static AppUsage.Version toVersion(List<@Nullable String> row) {
        return new AppUsage.Version(text(row, 0), text(row, 1), number(row, 2));
    }

    private static AppUsage.Source toSource(List<@Nullable String> row) {
        return new AppUsage.Source(text(row, 0), text(row, 1), number(row, 2));
    }

    private static AppUsage.DailyCrash toCrash(List<@Nullable String> row) {
        return new AppUsage.DailyCrash(date(row, 0), number(row, 1), number(row, 2), number(row, 3));
    }

    private static AppUsage.CrashIssue toIssue(List<@Nullable String> row) {
        return new AppUsage.CrashIssue(
                text(row, 0),
                text(row, 1),
                row.get(2),
                Boolean.parseBoolean(row.get(3)),
                number(row, 4),
                number(row, 5),
                row.get(6),
                Instant.parse(text(row, 7)));
    }

    private static String text(List<@Nullable String> row, int index) {
        String value = row.get(index);
        return value == null ? "" : value;
    }

    private static long number(List<@Nullable String> row, int index) {
        String value = row.get(index);
        return value == null ? 0 : Long.parseLong(value);
    }

    private static LocalDate date(List<@Nullable String> row, int index) {
        return LocalDate.parse(text(row, index), SUFFIX);
    }

    record QueryRequest(
            String query, boolean useLegacySql, String parameterMode, List<Parameter> queryParameters, long timeoutMs) {

        static QueryRequest of(String query, Map<String, String> parameters, long timeoutMs) {
            return new QueryRequest(
                    query,
                    false,
                    "NAMED",
                    parameters.entrySet().stream()
                            .map(entry -> new Parameter(
                                    entry.getKey(),
                                    new Parameter.Type("STRING"),
                                    new Parameter.Value(entry.getValue())))
                            .toList(),
                    timeoutMs);
        }

        record Parameter(String name, Type parameterType, Value parameterValue) {

            record Type(String type) {}

            record Value(String value) {}
        }
    }

    record QueryResponse(boolean jobComplete, @Nullable List<Row> rows) {

        List<List<@Nullable String>> values() {
            if (rows == null) {
                return List.of();
            }
            return rows.stream()
                    .map(row -> row.f().stream().map(Cell::v).toList())
                    .toList();
        }

        record Row(List<Cell> f) {}

        record Cell(@Nullable String v) {}
    }
}
