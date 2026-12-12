package com.fitset.core.report.controller;

import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.global.support.ApiDocumentTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("신고 API 문서")
class ReportApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    @DisplayName("신고")
    void createReport() throws Exception {
        mockMvc.perform(
                        post("/api/v1/reports")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "targetType": "COMMENT",
                                  "targetId": "0199a1b2-0000-7000-8000-000000000601",
                                  "reason": "OTHER",
                                  "detail": "같은 광고 댓글을 여러 피드에 남겨요"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "report-create",
                        ResourceSnippetParameters.builder()
                                .tag("신고")
                                .summary("신고")
                                .description("피드 글·댓글·사용자를 신고한다. 신고 순간의 작성자 닉네임·글 제목·본문·댓글 본문을 함께 남기고, "
                                        + "운영자 슬랙으로 알린다. 같은 대상을 다시 신고하면 저장하지 않고 그대로 성공한다. "
                                        + "내 글·내 댓글·나 자신은 신고할 수 없고(400 REPORT_SELF_NOT_ALLOWED), "
                                        + "대상이 없으면 404(FEED_NOT_FOUND·COMMENT_NOT_FOUND·USER_NOT_FOUND).")
                                .requestFields(
                                        fieldWithPath("targetType")
                                                .type(STRING)
                                                .description("신고 대상 종류 (FEED: 피드 글·COMMENT: 댓글·USER: 사용자). 필수"),
                                        fieldWithPath("targetId")
                                                .type(STRING)
                                                .description("신고 대상 ID (피드 ID·댓글 ID·사용자 ID). 필수"),
                                        fieldWithPath("reason")
                                                .type(STRING)
                                                .description(
                                                        "신고 사유 (SPAM: 스팸·ABUSE: 욕설·괴롭힘·HATE: 혐오·SEXUAL: 음란물·OTHER: 기타). 필수"),
                                        fieldWithPath("detail")
                                                .type(STRING)
                                                .description("신고 설명 (최대 500자). 사유가 OTHER 일 때 보낸다")
                                                .optional())
                                .build()));
    }
}
