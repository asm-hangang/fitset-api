package com.fitset.api.social.comment.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.feed.Feed;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class CommentApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID 기록(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    @Nested
    class 사용자는_댓글을_달_수_있다 {

        @Test
        void 프로필이_있으면_201과_만들어진_식별자만_응답() throws Exception {
            // given
            UUID commenter = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(commenter));
            UUID feedId = saveBenchFeed(UUID.randomUUID());

            // when & then
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.commentId").exists());
        }

        @Test
        void 본문이_비면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "content": "" }"""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_댓글을_삭제할_수_있다 {

        @Test
        void 댓글_작성자가_지우면_204_이고_상세에서_사라진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(owner));
            userProfileRepository.save(UserProfileFixture.profile(commenter));
            UUID feedId = saveBenchFeed(owner);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT)).getId();

            // when & then
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(jsonPath("$.feed.comments.length()").value(0));
        }

        @Test
        void 피드_작성자가_지워도_204() throws Exception {
            UUID owner = UUID.randomUUID();
            UUID feedId = saveBenchFeed(owner);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT)).getId();

            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    class 사용자는_댓글에_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 누르면_204_이고_상세의_댓글에_반영된다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(other));
            UUID feedId = saveBenchFeed(me);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, other, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), other));

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.comments[0].likeCount").value(2))
                    .andExpect(jsonPath("$.feed.comments[0].likedByMe").value(true));
        }

        @Test
        void 두_번_눌러도_하나만_남는다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            UUID feedId = saveBenchFeed(me);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), me));

            // when
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.comments[0].likeCount").value(1));
        }

        @Test
        void 취소하면_204_이고_상세에서_사라진다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            UUID feedId = saveBenchFeed(me);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), me));

            // when
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.comments[0].likeCount").value(0))
                    .andExpect(jsonPath("$.feed.comments[0].likedByMe").value(false));
        }

        @Test
        void 좋아요가_달린_댓글도_지울_수_있다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            UUID feedId = saveBenchFeed(me);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), me));

            // when & then
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.comments.length()").value(0));
        }
    }
}
