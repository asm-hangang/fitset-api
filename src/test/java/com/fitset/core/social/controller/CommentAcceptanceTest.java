package com.fitset.core.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("댓글 관련 기능")
class CommentAcceptanceTest extends AcceptanceTestSupport {

    private UUID workoutIdOf(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    @Test
    @DisplayName("프로필이 있으면 댓글을 달 때 201과 만들어진 식별자만 응답한다")
    void createComment() throws Exception {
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
    @DisplayName("댓글 목록을 조회하면 좋아요 수와 내가 눌렀는지가 함께 오고, 차단한 사용자의 댓글은 빠진다")
    void getComments() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        UUID blocked = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(friend));
        userProfileRepository.save(UserProfileFixture.profile(blocked));
        UUID feedId = saveBenchFeed(me);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, friend, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentRepository.save(new FeedComment(feedId, blocked, FeedFixture.COMMENT_CONTENT));
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), me));
        mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", blocked).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(get("/api/v1/feeds/{feedId}/comments", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(commentId.toString()))
                .andExpect(jsonPath("$.items[0].author.userId").value(friend.toString()))
                .andExpect(jsonPath("$.items[0].likeCount").value(1))
                .andExpect(jsonPath("$.items[0].likedByMe").value(true));
    }

    @Test
    @DisplayName("본문이 비면 400 INVALID_REQUEST 를 응답한다")
    void createCommentWithBlankContent() throws Exception {
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "content": "" }"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("댓글 작성자가 지우면 204 이고 상세에서 사라진다")
    void deleteCommentByCommenter() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID commenter = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(commenter));
        UUID feedId = saveBenchFeed(owner);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT))
                .getId();

        // when & then
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(jsonPath("$.feed.comments.length()").value(0));
    }

    @Test
    @DisplayName("피드 작성자가 지워도 204 를 응답한다")
    void deleteCommentByFeedOwner() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID feedId = saveBenchFeed(owner);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, UUID.randomUUID(), FeedFixture.COMMENT_CONTENT))
                .getId();

        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("댓글 좋아요를 누르면 204 이고 상세의 댓글에 반영된다")
    void likeComment() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(other));
        UUID feedId = saveBenchFeed(me);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, other, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), other));

        // when
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.comments[0].likeCount").value(2))
                .andExpect(jsonPath("$.feed.comments[0].likedByMe").value(true));
    }

    @Test
    @DisplayName("댓글 좋아요를 두 번 눌러도 하나만 남는다")
    void likeCommentTwice() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID feedId = saveBenchFeed(me);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), me));

        // when
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.comments[0].likeCount").value(1));
    }

    @Test
    @DisplayName("댓글 좋아요를 취소하면 204 이고 상세에서 사라진다")
    void unlikeComment() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID feedId = saveBenchFeed(me);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), me));

        // when
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.comments[0].likeCount").value(0))
                .andExpect(jsonPath("$.feed.comments[0].likedByMe").value(false));
    }

    @Test
    @DisplayName("좋아요가 달린 댓글도 지울 수 있다")
    void deleteLikedComment() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID feedId = saveBenchFeed(me);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), me));

        // when & then
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.comments.length()").value(0));
    }
}
