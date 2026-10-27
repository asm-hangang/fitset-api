package com.fitset.admin.social.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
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
import com.fitset.admin.ApiDocumentTestSupport;
import com.fitset.admin.social.usecase.AdminGetLatestCommentsUseCase;
import com.fitset.admin.social.usecase.AdminGetLatestFeedsUseCase;
import com.fitset.admin.social.usecase.output.AdminCommentOutput;
import com.fitset.admin.social.usecase.output.AdminFeedOutput;
import com.fitset.core.domain.social.FeedVisibility;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AdminContentApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 콘텐츠";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000f1");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000c1");
    private static final UUID AUTHOR_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000003");

    @Test
    void 관리자_최근_피드_조회() throws Exception {
        given(adminGetLatestFeedsUseCase.execute(new AdminGetLatestFeedsUseCase.Input(0, 20)))
                .willReturn(new AdminGetLatestFeedsUseCase.Output(List.of(
                new AdminFeedOutput(
                        FEED_ID, AUTHOR_ID, "이주한", "금요일 저녁 가슴 운동", "오늘 3대 500 달성", FeedVisibility.PUBLIC,
                        12, 3, Instant.parse("2026-10-01T11:00:00Z"))),
                false));

        mockMvc.perform(get("/api/v1/admin/feeds")
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document("admin-feed-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("최근 피드 조회")
                        .description("공개 범위와 관계없이 모든 피드를 최신순으로 한 페이지씩 돌려준다.")
                        .queryParameters(
                                ResourceDocumentation.parameterWithName("page").type(SimpleType.INTEGER).description("0 부터 시작하는 페이지 번호. 기본 0").optional(),
                                ResourceDocumentation.parameterWithName("limit").type(SimpleType.INTEGER).description("페이지당 개수(1~100). 기본 20").optional())
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("피드 목록"),
                                fieldWithPath("items[].id").type(STRING).description("피드 ID"),
                                fieldWithPath("items[].userId").type(STRING).description("작성자 ID"),
                                fieldWithPath("items[].nickname").type(STRING).description("작성자 닉네임").optional(),
                                fieldWithPath("items[].title").type(STRING).description("제목"),
                                fieldWithPath("items[].content").type(STRING).description("본문").optional(),
                                fieldWithPath("items[].visibility").type(STRING).description("공개 범위(PUBLIC·PRIVATE)"),
                                fieldWithPath("items[].likeCount").type(NUMBER).description("좋아요 수"),
                                fieldWithPath("items[].commentCount").type(NUMBER).description("댓글 수"),
                                fieldWithPath("items[].createdAt").type(STRING).description("작성 시각(UTC)"),
                                fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                        .build()));
    }

    @Test
    void 관리자_피드_삭제() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", FEED_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document("admin-feed-delete", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("피드 삭제")
                        .description("작성자와 관계없이 피드를 좋아요·댓글·알림과 함께 지운다.")
                        .pathParameters(ResourceDocumentation.parameterWithName("feedId").description("피드 ID"))
                        .build()));
    }

    @Test
    void 관리자_최근_댓글_조회() throws Exception {
        given(adminGetLatestCommentsUseCase.execute(new AdminGetLatestCommentsUseCase.Input(0, 20)))
                .willReturn(new AdminGetLatestCommentsUseCase.Output(List.of(
                new AdminCommentOutput(
                        COMMENT_ID, FEED_ID, AUTHOR_ID, "이주한", "광고 링크 도배", Instant.parse("2026-10-01T11:05:00Z"))),
                false));

        mockMvc.perform(get("/api/v1/admin/comments")
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document("admin-comment-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("최근 댓글 조회")
                        .description("모든 댓글을 최신순으로 한 페이지씩 돌려준다.")
                        .queryParameters(
                                ResourceDocumentation.parameterWithName("page").type(SimpleType.INTEGER).description("0 부터 시작하는 페이지 번호. 기본 0").optional(),
                                ResourceDocumentation.parameterWithName("limit").type(SimpleType.INTEGER).description("페이지당 개수(1~100). 기본 20").optional())
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("댓글 목록"),
                                fieldWithPath("items[].id").type(STRING).description("댓글 ID"),
                                fieldWithPath("items[].feedId").type(STRING).description("댓글이 달린 피드 ID"),
                                fieldWithPath("items[].userId").type(STRING).description("작성자 ID"),
                                fieldWithPath("items[].nickname").type(STRING).description("작성자 닉네임").optional(),
                                fieldWithPath("items[].content").type(STRING).description("본문"),
                                fieldWithPath("items[].createdAt").type(STRING).description("작성 시각(UTC)"),
                                fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                        .build()));
    }

    @Test
    void 관리자_댓글_삭제() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/comments/{commentId}", COMMENT_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document("admin-comment-delete", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("댓글 삭제")
                        .description("작성자와 관계없이 댓글을 좋아요·알림과 함께 지운다.")
                        .pathParameters(ResourceDocumentation.parameterWithName("commentId").description("댓글 ID"))
                        .build()));
    }
}
