package com.fitset.admin.auth.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.admin.auth.dto.AccessLogListResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 접속기록 API 문서")
class AdminAccessLogApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 접속기록";

    @Test
    @DisplayName("관리자 접속기록 목록 조회")
    void getAccessLogs() throws Exception {
        LocalDate from = LocalDate.parse("2026-11-01");
        LocalDate to = LocalDate.parse("2026-11-30");
        given(adminAccessLogService.getAccessLogs(LOGIN_ADMIN_ID, from, to, PageQuery.of(0, 50)))
                .willReturn(new AccessLogListResponse(
                        List.of(new AccessLogListResponse.AccessLogResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-0000000000f1"),
                                LOGIN_ADMIN_ID,
                                "admin",
                                "운영자",
                                "GET",
                                "/api/v1/admin/users/0199a1b2-0000-7000-8000-000000000002",
                                200,
                                "203.0.113.7",
                                Instant.parse("2026-11-12T03:00:00Z"))),
                        false));

        mockMvc.perform(get("/api/v1/admin/access-logs")
                        .param("adminId", LOGIN_ADMIN_ID.toString())
                        .param("from", "2026-11-01")
                        .param("to", "2026-11-30")
                        .param("page", "0")
                        .param("limit", "50")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-access-log-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("접속기록 목록 조회")
                                .description(
                                        "관리자 API 요청 기록을 최신순으로 한 페이지씩 돌려준다. 기간은 KST 날짜로 시작일 0시부터 끝날 24시까지이고 최대 180일이다. 시작일이 끝날보다 늦거나 180일을 넘으면 400 INVALID_REQUEST.")
                                .queryParameters(
                                        ResourceDocumentation.parameterWithName("adminId")
                                                .description("이 관리자의 기록만. 생략하면 전체")
                                                .optional(),
                                        ResourceDocumentation.parameterWithName("from")
                                                .description("시작일(KST, yyyy-MM-dd). 필수"),
                                        ResourceDocumentation.parameterWithName("to")
                                                .description("끝날(KST, yyyy-MM-dd, 포함). 필수"),
                                        ResourceDocumentation.parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        ResourceDocumentation.parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수(1~100). 기본 50")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("접속기록 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("접속기록 ID"),
                                        fieldWithPath("items[].adminId")
                                                .type(STRING)
                                                .description("요청한 관리자 ID"),
                                        fieldWithPath("items[].adminLoginId")
                                                .type(STRING)
                                                .description("관리자 아이디. 계정이 지워졌으면 null")
                                                .optional(),
                                        fieldWithPath("items[].adminName")
                                                .type(STRING)
                                                .description("관리자 이름. 계정이 지워졌으면 null")
                                                .optional(),
                                        fieldWithPath("items[].method")
                                                .type(STRING)
                                                .description("HTTP 메서드"),
                                        fieldWithPath("items[].uri")
                                                .type(STRING)
                                                .description("요청 경로와 쿼리(500자까지)"),
                                        fieldWithPath("items[].status")
                                                .type(NUMBER)
                                                .description("응답 상태 코드"),
                                        fieldWithPath("items[].ipAddress")
                                                .type(STRING)
                                                .description("접속 IP")
                                                .optional(),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("요청 시각(UTC)"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                                .build()));
    }
}
