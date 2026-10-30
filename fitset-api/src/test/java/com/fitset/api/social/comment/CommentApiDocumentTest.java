package com.fitset.api.social.comment;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.ApiDocumentTestSupport;
import com.fitset.api.social.comment.dto.CreateCommentResponse;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class CommentApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");

    @Nested
    class 댓글 {

        @Test
        void 댓글_작성() throws Exception {
            given(commentService.createComment(eq(LOGIN_USER_ID), eq(FEED_ID), any())).willReturn(new CreateCommentResponse(COMMENT_ID));

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "content": "대단해요!"
                                    }"""))
                    .andExpect(status().isCreated())
                    .andDo(document("feed-comment-create", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 작성")
                            .description("피드에 댓글을 달고 만들어진 식별자를 돌려준다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .requestFields(fieldWithPath("content").type(STRING).description("댓글 내용 (공백 불가, 최대 500자). 필수"))
                            .responseFields(fieldWithPath("commentId").type(STRING).description("만들어진 댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_삭제() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-delete", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 삭제")
                            .description("댓글과 그 댓글의 좋아요를 삭제한다. 댓글 작성자 또는 피드 작성자가 삭제할 수 있다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_좋아요() throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-like", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 좋아요")
                            .description("댓글에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_좋아요_취소() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-unlike", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 좋아요 취소")
                            .description("댓글에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }
    }
}
