package com.fitset.admin.metrics.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.dto.DashboardResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 대시보드 API 문서")
class AdminDashboardApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    @DisplayName("관리자 대시보드 조회")
    void getDashboard() throws Exception {
        LocalDate today = LocalDate.parse("2026-10-01");
        given(adminDashboardService.getDashboard())
                .willReturn(new DashboardResponse(
                        1280,
                        12,
                        12,
                        15420,
                        240,
                        198,
                        3310,
                        4,
                        MetricsPeriod.recentDaysUntil(Instant.parse("2026-10-01T03:00:00Z")).dates().stream()
                                .map(date -> date.equals(today)
                                        ? new DashboardResponse.DailyResponse(date, 12, 240, 198)
                                        : new DashboardResponse.DailyResponse(date, 0, 0, 0))
                                .toList()));

        mockMvc.perform(get("/api/v1/admin/dashboard").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-dashboard",
                        ResourceSnippetParameters.builder()
                                .tag("관리자 대시보드")
                                .summary("서비스 지표 조회")
                                .description(
                                        "누적 수치와 최근 30일(KST, 오늘 포함) 일별 가입·운동 추이를 돌려준다. 운동 기록은 삭제된 것을 빼고 시작 시각 기준으로 센다.")
                                .responseFields(
                                        fieldWithPath("totalUserCount")
                                                .type(NUMBER)
                                                .description("전체 가입자 수"),
                                        fieldWithPath("todaySignupCount")
                                                .type(NUMBER)
                                                .description("오늘(KST) 가입자 수"),
                                        fieldWithPath("weekSignupCount")
                                                .type(NUMBER)
                                                .description("최근 7일(오늘 포함) 가입자 수"),
                                        fieldWithPath("totalWorkoutCount")
                                                .type(NUMBER)
                                                .description("전체 운동 기록 수(삭제 제외)"),
                                        fieldWithPath("todayWorkoutCount")
                                                .type(NUMBER)
                                                .description("오늘 운동 기록 수"),
                                        fieldWithPath("todayWorkoutUserCount")
                                                .type(NUMBER)
                                                .description("오늘 운동을 기록한 사용자 수"),
                                        fieldWithPath("totalFeedCount")
                                                .type(NUMBER)
                                                .description("전체 피드 수"),
                                        fieldWithPath("receivedReportCount")
                                                .type(NUMBER)
                                                .description("미처리(RECEIVED) 신고 수"),
                                        fieldWithPath("daily")
                                                .type(ARRAY)
                                                .description("최근 30일 일별 추이(오래된 날부터, 기록 없는 날은 0)"),
                                        fieldWithPath("daily[].date")
                                                .type(STRING)
                                                .description("날짜(KST)"),
                                        fieldWithPath("daily[].signupCount")
                                                .type(NUMBER)
                                                .description("가입자 수"),
                                        fieldWithPath("daily[].workoutCount")
                                                .type(NUMBER)
                                                .description("운동 기록 수"),
                                        fieldWithPath("daily[].workoutUserCount")
                                                .type(NUMBER)
                                                .description("운동을 기록한 사용자 수"))
                                .build()));
    }
}
