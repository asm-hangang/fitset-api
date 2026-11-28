package com.fitset.admin.metrics.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ServerErrorCode;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@DisplayName("앱 이용 지표 클라이언트")
class AppAnalyticsClientTest {

    private static final String QUERY_URL = "https://bigquery.test/projects/fitset-test/queries";
    private static final AnalyticsProperties PROPERTIES =
            new AnalyticsProperties("fitset-test", "analytics_1.events", "firebase_crashlytics.app");

    private final LocalDate start = LocalDate.parse("2026-11-04");
    private final LocalDate end = LocalDate.parse("2026-11-10");
    private final LocalDate previousStart = LocalDate.parse("2026-10-28");

    private RestClient.Builder builder;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder().baseUrl("https://bigquery.test");
        server = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
    }

    private AppAnalyticsClient clientWithToken() {
        GoogleCredentials credentials = GoogleCredentials.create(
                new AccessToken("test-token", Date.from(Instant.now().plusSeconds(3600))));
        return new AppAnalyticsClient(builder.build(), credentials, PROPERTIES);
    }

    private static String rowsFor(String sql) {
        if (sql.contains("'current', 'previous'")) {
            return rows(
                    "[\"current\",\"585\",\"565\",\"765\",\"172\",\"78378\"]",
                    "[\"previous\",\"10\",\"8\",\"12\",\"1\",\"900\"]");
        }
        if (sql.contains("GROUP BY event_date")) {
            return rows("[\"20261109\",\"161\",\"113\",\"173\",\"46\",\"20775\"]");
        }
        if (sql.contains("firebase_screen")) {
            return rows("[\"Home\",\"1118\",\"273\"]");
        }
        if (sql.contains("traffic_source")) {
            return rows("[\"apps.instagram.com\",\"(none)\",\"383\"]");
        }
        if (sql.contains("app_info.version")) {
            return rows("[\"ANDROID\",\"1.0\",\"567\"]");
        }
        if (sql.contains("issue_id")) {
            return rows(
                    "[\"abc\",\"WearableException\",null,\"false\",\"58\",\"17\",\"1.0\",\"2026-11-08T03:56:27Z\"]");
        }
        if (sql.contains("COUNTIF(is_fatal)")) {
            return rows("[\"20261107\",\"0\",\"30\",\"11\"]");
        }
        return rows("[\"workout_start\",\"255\",\"192\"]");
    }

    private static String rows(String... values) {
        StringBuilder json = new StringBuilder("{\"jobComplete\":true,\"rows\":[");
        for (int i = 0; i < values.length; i++) {
            json.append(i == 0 ? "" : ",").append("{\"f\":[");
            String[] cells = values[i].substring(1, values[i].length() - 1).split(",");
            for (int c = 0; c < cells.length; c++) {
                json.append(c == 0 ? "" : ",")
                        .append("{\"v\":")
                        .append(cells[c])
                        .append("}");
            }
            json.append("]}");
        }
        return json.append("]}").toString();
    }

    @Nested
    @DisplayName("기간의 이용 지표를 읽을 때")
    class FetchUsage {

        @Test
        @DisplayName("토큰을 실어 쿼리를 나눠 보내고 행을 지표로 바꾼다")
        void sendsQueriesWithTokenAndMapsRows() {
            // given
            server.expect(ExpectedCount.times(8), requestTo(QUERY_URL))
                    .andExpect(method(HttpMethod.POST))
                    .andExpect(header("Authorization", "Bearer test-token"))
                    .andRespond(request -> {
                        String body = ((MockClientHttpRequest) request).getBodyAsString(StandardCharsets.UTF_8);
                        MockClientHttpResponse response = new MockClientHttpResponse(
                                rowsFor(body).getBytes(StandardCharsets.UTF_8), HttpStatus.OK);
                        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                        return response;
                    });

            // when
            AppUsage usage = clientWithToken().fetchUsage(start, end, previousStart);

            // then
            assertThat(usage.current()).isEqualTo(new AppUsage.Total(585, 565, 765, 172, 78378));
            assertThat(usage.previous().activeUsers()).isEqualTo(10);
            assertThat(usage.daily())
                    .containsExactly(new AppUsage.Daily(LocalDate.parse("2026-11-09"), 161, 113, 173, 46, 20775));
            assertThat(usage.events()).containsExactly(new AppUsage.Event("workout_start", 255, 192));
            assertThat(usage.screens()).containsExactly(new AppUsage.Screen("Home", 1118, 273));
            assertThat(usage.sources()).containsExactly(new AppUsage.Source("apps.instagram.com", "(none)", 383));
            assertThat(usage.versions()).containsExactly(new AppUsage.Version("ANDROID", "1.0", 567));
            assertThat(usage.crashes())
                    .containsExactly(new AppUsage.DailyCrash(LocalDate.parse("2026-11-07"), 0, 30, 11));
            assertThat(usage.crashIssues()).singleElement().satisfies(issue -> {
                assertThat(issue.subtitle()).isNull();
                assertThat(issue.fatal()).isFalse();
                assertThat(issue.lastSeenAt()).isEqualTo(Instant.parse("2026-11-08T03:56:27Z"));
            });
            server.verify();
        }

        @Test
        @DisplayName("인증 정보가 없으면 ANALYTICS_UNAVAILABLE 예외가 발생한다")
        void unavailableWithoutCredentials() {
            AppAnalyticsClient client = new AppAnalyticsClient(builder.build(), null, PROPERTIES);

            assertThatThrownBy(() -> client.fetchUsage(start, end, previousStart))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.ANALYTICS_UNAVAILABLE);
        }

        @Test
        @DisplayName("BigQuery 가 오류를 내면 ANALYTICS_UNAVAILABLE 예외가 발생한다")
        void unavailableWhenBigQueryFails() {
            server.expect(ExpectedCount.manyTimes(), requestTo(QUERY_URL)).andRespond(withServerError());

            assertThatThrownBy(() -> clientWithToken().fetchUsage(start, end, previousStart))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ServerErrorCode.ANALYTICS_UNAVAILABLE);
        }
    }
}
