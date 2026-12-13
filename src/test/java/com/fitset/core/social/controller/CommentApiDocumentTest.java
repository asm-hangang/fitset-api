package com.fitset.core.social.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("댓글 API 문서")
class CommentApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");

    @Test
    @DisplayName("댓글 목록 조회")
    void getComments() throws Exception {
        given(commentService.getComments(LOGIN_USER_ID, FEED_ID))
                .willReturn(new CommentListResponse(List.of(new CommentListResponse.CommentResponse(
                        COMMENT_ID,
                        new CommentListResponse.AuthorResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000003"),
                                "득근왕",
                                "https://lh3.googleusercontent.com/a/fitset-sample"),
                        "대단해요!",
                        2,
                        false,
                        Instant.parse("2026-09-27T01:00:00Z")))));

        mockMvc.perform(get("/api/v1/feeds/{feedId}/comments", FEED_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "feed-comment-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 목록 조회")
                                .description("피드의 댓글을 오래된 순으로 모두 조회한다. 나와 차단 관계인 사용자의 댓글은 빠진다. "
                                        + "남의 나만 보기 피드면 403 FEED_FORBIDDEN, 없는 피드이거나 작성자와 차단 관계면 404 FEED_NOT_FOUND.")
                                .pathParameters(parameterWithName("feedId").description("피드 ID"))
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("댓글 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("댓글 ID"),
                                        fieldWithPath("items[].author")
                                                .type(OBJECT)
                                                .description("댓글 작성자"),
                                        fieldWithPath("items[].author.userId")
                                                .type(STRING)
                                                .description("댓글 작성자 사용자 ID"),
                                        fieldWithPath("items[].author.nickname")
                                                .type(STRING)
                                                .description("댓글 작성자 닉네임"),
                                        fieldWithPath("items[].author.profileImageUrl")
                                                .type(STRING)
                                                .description("댓글 작성자 프로필 사진 URL. 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].content")
                                                .type(STRING)
                                                .description("댓글 내용"),
                                        fieldWithPath("items[].likeCount")
                                                .type(NUMBER)
                                                .description("댓글 좋아요 수"),
                                        fieldWithPath("items[].likedByMe")
                                                .type(BOOLEAN)
                                                .description("내가 댓글에 좋아요를 눌렀는지"),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("댓글 작성 시각"))
                                .build()));
    }

    @Test
    @DisplayName("댓글 작성")
    void createComment() throws Exception {
        given(commentService.createComment(eq(LOGIN_USER_ID), eq(FEED_ID), any()))
                .willReturn(new CreateCommentResponse(COMMENT_ID));

        mockMvc.perform(
                        post("/api/v1/feeds/{feedId}/comments", FEED_ID)
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "content": "대단해요!"
                                }"""))
                .andExpect(status().isCreated())
                .andDo(document(
                        "feed-comment-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 작성")
                                .description("피드에 댓글을 달고 만들어진 식별자를 돌려준다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                                .pathParameters(parameterWithName("feedId").description("피드 ID"))
                                .requestFields(
                                        fieldWithPath("content").type(STRING).description("댓글 내용 (공백 불가, 최대 500자). 필수"))
                                .responseFields(
                                        fieldWithPath("commentId").type(STRING).description("만들어진 댓글 ID"))
                                .build()));
    }

    @Test
    @DisplayName("댓글 삭제")
    void deleteComment() throws Exception {
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", FEED_ID, COMMENT_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "feed-comment-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 삭제")
                                .description("댓글과 그 댓글의 좋아요를 삭제한다. 댓글 작성자 또는 피드 작성자가 삭제할 수 있다.")
                                .pathParameters(
                                        parameterWithName("feedId").description("피드 ID"),
                                        parameterWithName("commentId").description("댓글 ID"))
                                .build()));
    }

    @Test
    @DisplayName("댓글 좋아요")
    void likeComment() throws Exception {
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "feed-comment-like",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 좋아요")
                                .description(
                                        "댓글에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다. 댓글 작성자와 차단 관계면 404 COMMENT_NOT_FOUND를 반환한다.")
                                .pathParameters(
                                        parameterWithName("feedId").description("피드 ID"),
                                        parameterWithName("commentId").description("댓글 ID"))
                                .build()));
    }

    @Test
    @DisplayName("댓글 좋아요 취소")
    void unlikeComment() throws Exception {
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "feed-comment-unlike",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 좋아요 취소")
                                .description("댓글에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
                                .pathParameters(
                                        parameterWithName("feedId").description("피드 ID"),
                                        parameterWithName("commentId").description("댓글 ID"))
                                .build()));
    }
}
