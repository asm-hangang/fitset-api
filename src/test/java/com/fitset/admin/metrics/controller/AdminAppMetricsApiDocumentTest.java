package com.fitset.admin.metrics.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.admin.metrics.dto.AppMetricsResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("관리자 앱 이용 지표 API 문서")
class AdminAppMetricsApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    @DisplayName("앱 이용 지표 조회")
    void getAppMetrics() throws Exception {
        LocalDate end = LocalDate.parse("2026-11-10");
        LocalDate yesterday = LocalDate.parse("2026-11-09");
        given(adminAppMetricsService.getAppMetrics(7))
                .willReturn(new AppMetricsResponse(
                        LocalDate.parse("2026-11-04"),
                        end,
                        yesterday,
                        new AppMetricsResponse.SummaryResponse(585, 565, 765, 172, 78378),
                        new AppMetricsResponse.SummaryResponse(0, 0, 0, 0, 0),
                        List.of(new AppMetricsResponse.DailyResponse(yesterday, 161, 113, 173, 46, 20775)),
                        List.of(new AppMetricsResponse.EventResponse("workout_start", 255, 192)),
                        List.of(new AppMetricsResponse.ScreenResponse("Home", 1118, 273)),
                        List.of(new AppMetricsResponse.VersionResponse("ANDROID", "1.0", 567)),
                        List.of(new AppMetricsResponse.SourceResponse("apps.instagram.com", "(none)", 383)),
                        List.of(new AppMetricsResponse.CrashResponse(yesterday, 0, 20, 4)),
                        List.of(new AppMetricsResponse.CrashIssueResponse(
                                "2552986c7d5a1dc09d709fa104e6cf52",
                                "com.google.android.gms.common.internal.ApiExceptionUtil.fromStatus",
                                "ApiException - 17: API: Wearable.API is not available on this device.",
                                false,
                                58,
                                17,
                                "1.0",
                                Instant.parse("2026-11-08T03:56:27Z")))));

        mockMvc.perform(get("/api/v1/admin/metrics/app")
                        .param("days", "7")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-metrics-app",
                        ResourceSnippetParameters.builder()
                                .tag("관리자 지표")
                                .summary("앱 이용 지표 조회")
                                .description(
                                        "Firebase Analytics·Crashlytics 를 BigQuery 에서 읽어 앱 사용자·설치·삭제·세션·이용 시간, 이벤트·화면별 사용, 앱 버전, 유입 경로, 크래시를 돌려준다. "
                                                + "BigQuery 내보내기는 하루 한 번이라 오늘·어제 값은 비어 있을 수 있다. BigQuery 를 읽지 못하면 500 ANALYTICS_UNAVAILABLE.")
                                .queryParameters(ResourceDocumentation.parameterWithName("days")
                                        .type(SimpleType.INTEGER)
                                        .description("오늘(KST)을 포함한 기간 일수(1~180). 기본 30. 지난 기간은 그 바로 앞의 같은 일수다")
                                        .optional())
                                .responseFields(concat(
                                        List.of(
                                                fieldWithPath("startDate")
                                                        .type(STRING)
                                                        .description("기간 첫날(KST)"),
                                                fieldWithPath("endDate")
                                                        .type(STRING)
                                                        .description("기간 마지막 날(KST, 오늘)"),
                                                fieldWithPath("latestDataDate")
                                                        .type(STRING)
                                                        .description("기간 안에서 데이터가 있는 마지막 날. 없으면 null")
                                                        .optional(),
                                                fieldWithPath("current")
                                                        .type(OBJECT)
                                                        .description("기간 합계"),
                                                fieldWithPath("previous")
                                                        .type(OBJECT)
                                                        .description("지난 기간 합계")),
                                        summaryFields("current"),
                                        summaryFields("previous"),
                                        List.of(
                                                fieldWithPath("daily")
                                                        .type(ARRAY)
                                                        .description("일별 추이(오래된 날부터, 없는 날은 0)"),
                                                fieldWithPath("daily[].date")
                                                        .type(STRING)
                                                        .description("날짜(KST)"),
                                                fieldWithPath("daily[].activeUserCount")
                                                        .type(NUMBER)
                                                        .description("앱을 쓴 사용자(기기) 수"),
                                                fieldWithPath("daily[].newUserCount")
                                                        .type(NUMBER)
                                                        .description("처음 연 사용자 수(first_open)"),
                                                fieldWithPath("daily[].sessionCount")
                                                        .type(NUMBER)
                                                        .description("세션 수(session_start)"),
                                                fieldWithPath("daily[].removedUserCount")
                                                        .type(NUMBER)
                                                        .description("앱을 지운 사용자 수(app_remove, 안드로이드만)"),
                                                fieldWithPath("daily[].engagementSeconds")
                                                        .type(NUMBER)
                                                        .description("앱을 화면에 띄워 쓴 시간 합(초)"),
                                                fieldWithPath("events")
                                                        .type(ARRAY)
                                                        .description("기간 이벤트별 수(많은 순)"),
                                                fieldWithPath("events[].name")
                                                        .type(STRING)
                                                        .description("이벤트 이름"),
                                                fieldWithPath("events[].eventCount")
                                                        .type(NUMBER)
                                                        .description("이벤트 수"),
                                                fieldWithPath("events[].userCount")
                                                        .type(NUMBER)
                                                        .description("이벤트를 남긴 사용자 수"),
                                                fieldWithPath("screens")
                                                        .type(ARRAY)
                                                        .description("조회가 많은 화면 최대 15개"),
                                                fieldWithPath("screens[].name")
                                                        .type(STRING)
                                                        .description("화면 이름(firebase_screen)"),
                                                fieldWithPath("screens[].viewCount")
                                                        .type(NUMBER)
                                                        .description("조회 수"),
                                                fieldWithPath("screens[].userCount")
                                                        .type(NUMBER)
                                                        .description("본 사용자 수"),
                                                fieldWithPath("versions")
                                                        .type(ARRAY)
                                                        .description("플랫폼·앱 버전별 사용자 수"),
                                                fieldWithPath("versions[].platform")
                                                        .type(STRING)
                                                        .description("플랫폼(ANDROID·IOS)"),
                                                fieldWithPath("versions[].version")
                                                        .type(STRING)
                                                        .description("앱 버전"),
                                                fieldWithPath("versions[].userCount")
                                                        .type(NUMBER)
                                                        .description("사용자 수"),
                                                fieldWithPath("sources")
                                                        .type(ARRAY)
                                                        .description("처음 연 사용자의 유입 경로 최대 10개"),
                                                fieldWithPath("sources[].source")
                                                        .type(STRING)
                                                        .description("유입 출처"),
                                                fieldWithPath("sources[].medium")
                                                        .type(STRING)
                                                        .description("유입 매체"),
                                                fieldWithPath("sources[].userCount")
                                                        .type(NUMBER)
                                                        .description("사용자 수"),
                                                fieldWithPath("crashes")
                                                        .type(ARRAY)
                                                        .description("일별 크래시(오래된 날부터, 없는 날은 0)"),
                                                fieldWithPath("crashes[].date")
                                                        .type(STRING)
                                                        .description("날짜(KST)"),
                                                fieldWithPath("crashes[].fatalCount")
                                                        .type(NUMBER)
                                                        .description("앱이 꺼진 크래시 수"),
                                                fieldWithPath("crashes[].nonFatalCount")
                                                        .type(NUMBER)
                                                        .description("앱이 꺼지지 않은 오류 수"),
                                                fieldWithPath("crashes[].userCount")
                                                        .type(NUMBER)
                                                        .description("오류를 겪은 설치 수"),
                                                fieldWithPath("crashIssues")
                                                        .type(ARRAY)
                                                        .description("기간에 많이 난 크래시 이슈 최대 10개"),
                                                fieldWithPath("crashIssues[].issueId")
                                                        .type(STRING)
                                                        .description("Crashlytics 이슈 ID"),
                                                fieldWithPath("crashIssues[].title")
                                                        .type(STRING)
                                                        .description("이슈 제목(주로 위치)"),
                                                fieldWithPath("crashIssues[].subtitle")
                                                        .type(STRING)
                                                        .description("이슈 부제(주로 예외)")
                                                        .optional(),
                                                fieldWithPath("crashIssues[].fatal")
                                                        .type(BOOLEAN)
                                                        .description("앱이 꺼진 크래시가 하나라도 있는지"),
                                                fieldWithPath("crashIssues[].eventCount")
                                                        .type(NUMBER)
                                                        .description("발생 수"),
                                                fieldWithPath("crashIssues[].userCount")
                                                        .type(NUMBER)
                                                        .description("겪은 설치 수"),
                                                fieldWithPath("crashIssues[].latestVersion")
                                                        .type(STRING)
                                                        .description("발생한 가장 높은 앱 버전")
                                                        .optional(),
                                                fieldWithPath("crashIssues[].lastSeenAt")
                                                        .type(STRING)
                                                        .description("마지막 발생 시각(UTC)"))))
                                .build()));
    }

    private static List<FieldDescriptor> summaryFields(String prefix) {
        return List.of(
                fieldWithPath(prefix + ".activeUserCount").type(NUMBER).description("앱을 쓴 사용자(기기) 수(중복 제외)"),
                fieldWithPath(prefix + ".newUserCount").type(NUMBER).description("처음 연 사용자 수"),
                fieldWithPath(prefix + ".sessionCount").type(NUMBER).description("세션 수"),
                fieldWithPath(prefix + ".removedUserCount").type(NUMBER).description("앱을 지운 사용자 수"),
                fieldWithPath(prefix + ".engagementSeconds").type(NUMBER).description("이용 시간 합(초)"));
    }

    @SafeVarargs
    private static List<FieldDescriptor> concat(List<FieldDescriptor>... groups) {
        return Arrays.stream(groups).flatMap(List::stream).toList();
    }
}
