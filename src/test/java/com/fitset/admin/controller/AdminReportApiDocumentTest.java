package com.fitset.admin.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.patch;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.admin.dto.ReportListResponse;
import com.fitset.domain.report.ReportReason;
import com.fitset.domain.report.ReportStatus;
import com.fitset.domain.report.ReportTargetType;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("관리자 신고 API 문서")
class AdminReportApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 신고";
    private static final UUID REPORT_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000e1");

    @Test
    @DisplayName("관리자 신고 목록 조회")
    void getReports() throws Exception {
        given(adminReportService.getReports(ReportStatus.RECEIVED, PageQuery.of(0, 20)))
                .willReturn(new ReportListResponse(List.of(
                new ReportListResponse.ReportResponse(
                        REPORT_ID,
                        UUID.fromString("0199a1b2-0000-7000-8000-000000000002"),
                        "김진호",
                        ReportTargetType.COMMENT,
                        UUID.fromString("0199a1b2-0000-7000-8000-0000000000c1"),
                        UUID.fromString("0199a1b2-0000-7000-8000-000000000003"),
                        "이주한",
                        null,
                        "광고 링크 도배",
                        ReportReason.SPAM,
                        "같은 댓글을 여러 피드에 남김",
                        ReportStatus.RECEIVED,
                        Instant.parse("2026-10-01T09:30:00Z"))),
                false));

        mockMvc.perform(get("/api/v1/admin/reports")
                        .param("status", "RECEIVED")
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document("admin-report-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("신고 목록 조회")
                        .description("신고를 최신순으로 한 페이지씩 돌려준다. 대상 작성자·제목·본문은 신고 순간의 스냅샷이다.")
                        .queryParameters(
                                ResourceDocumentation.parameterWithName("status").description("신고 상태(RECEIVED·RESOLVED·DISMISSED). 생략하면 전체").optional(),
                                ResourceDocumentation.parameterWithName("page").type(SimpleType.INTEGER).description("0 부터 시작하는 페이지 번호. 기본 0").optional(),
                                ResourceDocumentation.parameterWithName("limit").type(SimpleType.INTEGER).description("페이지당 개수(1~100). 기본 20").optional())
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("신고 목록"),
                                fieldWithPath("items[].id").type(STRING).description("신고 ID"),
                                fieldWithPath("items[].reporterId").type(STRING).description("신고자 ID"),
                                fieldWithPath("items[].reporterNickname").type(STRING).description("신고자 닉네임. 탈퇴했으면 null").optional(),
                                fieldWithPath("items[].targetType").type(STRING).description("대상 종류(FEED·COMMENT·USER)"),
                                fieldWithPath("items[].targetId").type(STRING).description("대상 ID"),
                                fieldWithPath("items[].targetUserId").type(STRING).description("대상 작성자(사용자) ID"),
                                fieldWithPath("items[].targetNickname").type(STRING).description("신고 순간의 대상 작성자 닉네임"),
                                fieldWithPath("items[].targetTitle").type(STRING).description("신고 순간의 피드 제목. 피드가 아니면 null").optional(),
                                fieldWithPath("items[].targetContent").type(STRING).description("신고 순간의 피드·댓글 본문. 사용자 신고면 null").optional(),
                                fieldWithPath("items[].reason").type(STRING).description("신고 사유(SPAM·ABUSE·HATE·SEXUAL·OTHER)"),
                                fieldWithPath("items[].detail").type(STRING).description("신고자가 적은 상세 사유").optional(),
                                fieldWithPath("items[].status").type(STRING).description("신고 상태(RECEIVED·RESOLVED·DISMISSED)"),
                                fieldWithPath("items[].createdAt").type(STRING).description("신고 시각(UTC)"),
                                fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                        .build()));
    }

    @Test
    @DisplayName("관리자 신고 처리")
    void updateReport() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/reports/{reportId}", REPORT_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESOLVED"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document("admin-report-update", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("신고 처리")
                        .description("접수된 신고를 조치(RESOLVED)하거나 기각(DISMISSED)한다. 같은 대상에 접수된 다른 신고도 함께 같은 상태가 된다. 조치하면 대상 피드·댓글을 좋아요·댓글·알림과 함께 지운다(사용자 신고는 상태만 바뀐다). 이미 처리된 신고면 409 REPORT_ALREADY_HANDLED.")
                        .pathParameters(ResourceDocumentation.parameterWithName("reportId").description("신고 ID"))
                        .requestFields(
                                fieldWithPath("status").type(STRING).description("처리 결과(RESOLVED·DISMISSED). 필수"))
                        .build()));
    }
}
