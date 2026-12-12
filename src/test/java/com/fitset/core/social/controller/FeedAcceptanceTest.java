package com.fitset.core.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("피드 관련 기능")
class FeedAcceptanceTest extends FeedAcceptanceSupport {
    @Test
    @DisplayName("피드 목록은 내 피드와 팔로우한 사용자의 피드를 최신순으로 작성자·좋아요·댓글 수와 함께 준다")
    void getFeeds() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
        userProfileRepository.save(UserProfileFixture.profile(other, "타인"));
        saveFollow(me, other);
        Exercise bench = saveBenchPress();
        UUID olderId = saveBenchFeed(other, bench);
        UUID newerId = saveBenchFeed(me, bench);
        feedLikeRepository.save(new FeedLike(olderId, other));
        feedLikeRepository.save(new FeedLike(olderId, me));
        feedCommentRepository.save(new FeedComment(olderId, me, FeedFixture.COMMENT_CONTENT));
        // 좋아요·댓글 수는 커밋 뒤 Redis 에 쌓였다가 컬럼에 반영된다. 시드는 원본으로 다시 세어 반영된 상태로 맞춘다
        seedReactionCounts(olderId);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(newerId.toString()))
                .andExpect(jsonPath("$.items[0].author.nickname").value("본인"))
                .andExpect(jsonPath("$.items[0].title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.items[0].totalVolume").value(1080.0))
                .andExpect(jsonPath("$.items[0].primaryMuscles[0].name").value("가슴"))
                .andExpect(jsonPath("$.items[0].likeCount").value(0))
                .andExpect(jsonPath("$.items[0].likedByMe").value(false))
                .andExpect(jsonPath("$.items[0].commentCount").value(0))
                .andExpect(jsonPath("$.items[1].id").value(olderId.toString()))
                .andExpect(jsonPath("$.items[1].author.nickname").value("타인"))
                .andExpect(jsonPath("$.items[1].likeCount").value(2))
                .andExpect(jsonPath("$.items[1].likedByMe").value(true))
                .andExpect(jsonPath("$.items[1].commentCount").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("피드가 없으면 빈 배열을 응답한다")
    void getFeedsWhenEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("피드 목록은 페이지를 넘기면 그 다음부터 이어 준다")
    void getFeedsNextPage() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author));
        Exercise bench = saveBenchPress();
        UUID first = saveBenchFeed(author, bench);
        UUID second = saveBenchFeed(author, bench);
        UUID third = saveBenchFeed(author, bench);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").param("limit", "2").header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(third.toString()))
                .andExpect(jsonPath("$.items[1].id").value(second.toString()))
                .andExpect(jsonPath("$.hasNext").value(true));
        mockMvc.perform(get("/api/v1/feeds")
                        .param("limit", "2")
                        .param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(first.toString()))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("피드 상세는 댓글을 작성자 정보와 함께 오래된 순으로 준다")
    void getFeedDetailWithComments() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID commenter = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner, "글쓴이"));
        userProfileRepository.save(UserProfileFixture.profile(commenter, "댓글러"));
        UUID feedId = saveBenchFeed(owner);
        UUID firstCommentId = feedCommentRepository
                .save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT))
                .getId();
        UUID secondCommentId = feedCommentRepository
                .save(new FeedComment(feedId, owner, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedLikeRepository.save(new FeedLike(feedId, commenter));
        // 좋아요·댓글 수는 커밋 뒤 Redis 에 쌓였다가 컬럼에 반영된다. 시드는 원본으로 다시 세어 반영된 상태로 맞춘다
        seedReactionCounts(feedId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.id").value(feedId.toString()))
                .andExpect(jsonPath("$.feed.author.nickname").value("글쓴이"))
                .andExpect(jsonPath("$.feed.likeCount").value(1))
                .andExpect(jsonPath("$.feed.likedByMe").value(true))
                .andExpect(jsonPath("$.feed.comments.length()").value(2))
                .andExpect(jsonPath("$.feed.comments[0].id").value(firstCommentId.toString()))
                .andExpect(jsonPath("$.feed.comments[0].author.nickname").value("댓글러"))
                .andExpect(jsonPath("$.feed.comments[0].content").value("축하해요!"))
                .andExpect(jsonPath("$.feed.comments[1].id").value(secondCommentId.toString()))
                .andExpect(jsonPath("$.feed.comments[1].author.nickname").value("글쓴이"));
    }

    @Test
    @DisplayName("좋아요를 누르면 204 이고 상세에 내가 누른 것으로 보인다")
    void likeFeed() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner, "작성자"));
        userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
        UUID feedId = saveBenchFeed(owner);

        // when & then
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.likedByMe").value(true));
        assertThat(feedLikeRepository.existsByFeedIdAndUserId(feedId, me)).isTrue();
    }

    @Test
    @DisplayName("좋아요를 두 번 눌러도 하나만 남는다")
    void likeFeedTwice() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID feedId = saveBenchFeed(owner);
        feedLikeRepository.save(new FeedLike(feedId, me));

        // when & then
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        assertThat(new FeedCounts(feedLikeRepository.countAllByFeedIdIn(List.of(feedId))).countOf(feedId))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("좋아요를 취소하면 204 이고 상세에서 사라진다")
    void unlikeFeed() throws Exception {
        // given
        UUID owner = UUID.randomUUID();
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(owner));
        userProfileRepository.save(UserProfileFixture.profile(me));
        UUID feedId = saveBenchFeed(owner);
        feedLikeRepository.save(new FeedLike(feedId, me));

        // when & then
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.feed.likeCount").value(0))
                .andExpect(jsonPath("$.feed.likedByMe").value(false));
    }

    @Test
    @DisplayName("사용자 피드 목록은 그 사용자가 공유한 피드만 최신순으로 준다")
    void getUserFeeds() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me, "본인"));
        userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));
        Exercise bench = saveBenchPress();
        UUID olderId = saveBenchFeed(target, bench);
        saveBenchFeed(me, bench);
        UUID newerId = saveBenchFeed(target, bench);
        feedLikeRepository.save(new FeedLike(olderId, me));
        // 좋아요·댓글 수는 커밋 뒤 Redis 에 쌓였다가 컬럼에 반영된다. 시드는 원본으로 다시 세어 반영된 상태로 맞춘다
        seedReactionCounts(olderId);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", target).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(newerId.toString()))
                .andExpect(jsonPath("$.items[0].author.nickname").value("이주한"))
                .andExpect(jsonPath("$.items[1].id").value(olderId.toString()))
                .andExpect(jsonPath("$.items[1].likeCount").value(1))
                .andExpect(jsonPath("$.items[1].likedByMe").value(true))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("공유한 피드가 없으면 빈 배열을 응답한다")
    void getUserFeedsWhenEmpty() throws Exception {
        UUID target = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(target));

        mockMvc.perform(get("/api/v1/users/{userId}/feeds", target)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    private void seedReactionCounts(UUID feedId) {
        List<UUID> ids = List.of(feedId);
        FeedCounts likes = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(ids));
        FeedCounts comments = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(ids));
        feedRepository.updateReactionCounts(feedId, likes.countOf(feedId), comments.countOf(feedId));
    }
}
