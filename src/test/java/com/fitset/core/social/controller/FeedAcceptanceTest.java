package com.fitset.core.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("피드 관련 기능")
class FeedAcceptanceTest extends AcceptanceTestSupport {

    private void seedReactionCounts(UUID feedId) {
        List<UUID> ids = List.of(feedId);
        FeedCounts likes = new FeedCounts(feedLikeRepository.countAllByFeedIdIn(ids));
        FeedCounts comments = new FeedCounts(feedCommentRepository.countAllByFeedIdIn(ids));
        feedRepository.updateReactionCounts(feedId, likes.countOf(feedId), comments.countOf(feedId));
    }

    private UUID workoutIdOf(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    @Test
    @DisplayName("피드 목록의 workoutId 로 기록과 피드를 함께 받는다")
    void getWorkoutWithFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId, "헬창러"));
        UUID feedId = saveBenchFeed(userId);
        String workoutId = JsonPath.read(
                mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                        .andExpect(jsonPath("$.items[0].id").value(feedId.toString()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8),
                "$.items[0].workoutId");

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startedAt").value("2026-07-03T09:00:00Z"))
                .andExpect(jsonPath("$.activeDuration").value(3600))
                .andExpect(jsonPath("$.exercises.length()").value(1))
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0))
                .andExpect(jsonPath("$.feed.id").value(feedId.toString()))
                .andExpect(jsonPath("$.feed.author.nickname").value("헬창러"))
                .andExpect(jsonPath("$.feed.title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.feed.primaryMuscles.length()").value(1))
                .andExpect(jsonPath("$.feed.primaryMuscles[0].name").value("가슴"))
                .andExpect(jsonPath("$.feed.primaryMuscles[0].muscleId").exists())
                .andExpect(jsonPath("$.feed.secondaryMuscles[0].name").value("삼두"))
                .andExpect(jsonPath("$.feed.likeCount").value(0))
                .andExpect(jsonPath("$.feed.likedByMe").value(false))
                .andExpect(jsonPath("$.feed.comments.length()").value(0));
    }

    @Test
    @DisplayName("v2 기록 상세의 feedId 로 피드 글과 댓글을 따로 받는다")
    void getPostFromWorkoutFeedAndComments() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID commenter = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author, "헬창러"));
        userProfileRepository.save(UserProfileFixture.profile(commenter, "득근왕"));
        UUID feedId = saveBenchFeed(author);
        feedCommentRepository.save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT));

        // when & then
        mockMvc.perform(get("/api/v2/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2))
                .andExpect(jsonPath("$.feedId").value(feedId.toString()))
                .andExpect(jsonPath("$.feed").doesNotExist());
        mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId).header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(feedId.toString()))
                .andExpect(jsonPath("$.workoutId").value(workoutIdOf(feedId).toString()))
                .andExpect(jsonPath("$.author.nickname").value("헬창러"))
                .andExpect(jsonPath("$.title").value(FeedFixture.BENCH_FEED_TITLE))
                .andExpect(jsonPath("$.primaryMuscles[0].name").value("가슴"))
                .andExpect(jsonPath("$.likedByMe").value(false));
        mockMvc.perform(get("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].author.nickname").value("득근왕"))
                .andExpect(jsonPath("$.items[0].content").value(FeedFixture.COMMENT_CONTENT));
    }

    @Test
    @DisplayName("다른 사람의 공개 피드면 칼로리와 최고 기록을 작성자 기준으로 본다")
    void getWorkoutOfOtherUserUsesAuthorStats() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID viewer = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author));
        userProfileRepository.save(UserProfileFixture.profile(viewer));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(author, "70.0", "2026-07-01T00:00:00Z"));
        UUID feedId = saveBenchFeed(author);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(245))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.feed.likedByMe").value(false));
    }

    @Test
    @DisplayName("기록을 수정하면 피드에도 반영된다")
    void updateWorkoutReflectsFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(userId, bench);

        // when
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "startedAt": "2026-07-03T09:00:00Z",
                                  "endedAt": "2026-07-03T10:05:00Z",
                                  "activeDuration": 1800,
                                  "exercises": [
                                    { "exerciseId": "%s", "sets": [ { "weight": 80, "reps": 5 } ] }
                                  ]
                                }"""
                                        .formatted(bench.getId())))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].activeDuration").value(1800))
                .andExpect(jsonPath("$.items[0].setCount").value(1))
                .andExpect(jsonPath("$.items[0].totalVolume").value(400.0))
                .andExpect(jsonPath("$.items[0].maxWeight").value(80.0));
    }

    @Test
    @DisplayName("기록을 지우면 피드도 사라진다")
    void deleteWorkoutRemovesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        UUID feedId = saveBenchFeed(userId);
        UUID workoutId = workoutIdOf(feedId);

        // when
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
    }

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

    @Test
    @DisplayName("팔로우하지 않은 사용자의 피드는 목록에 없다")
    void getFeedsExcludesNotFollowed() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(stranger));
        saveBenchFeed(stranger);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("팔로우한 사용자의 나만 보기는 빠지고 내 나만 보기는 보인다")
    void getFeedsShowsOnlyMyPrivate() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(friend));
        saveFollow(me, friend);
        Exercise bench = saveBenchPress();
        saveBenchFeed(friend, bench, FeedVisibility.PRIVATE, false);
        UUID friendPublic = saveBenchFeed(friend, bench, FeedVisibility.PUBLIC, false);
        UUID myPrivate = saveBenchFeed(me, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(myPrivate.toString()))
                .andExpect(jsonPath("$.items[1].id").value(friendPublic.toString()));
    }

    @Test
    @DisplayName("기록을 저장할 때 고른 공개 범위와 무게 숨기기가 그대로 읽힌다")
    void getWorkoutKeepsVisibilityAndHideWeight() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(me, bench, FeedVisibility.PRIVATE, true);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.feed.hideWeight").value(true))
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
    }

    @Test
    @DisplayName("무게를 숨긴 피드는 작성자가 아니면 중량이 null 이다")
    void hideWeightHidesFromOthers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID friend = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(friend));
        saveFollow(me, friend);
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(friend, bench, FeedVisibility.PUBLIC, true);

        // when & then
        mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(jsonPath("$.items[0].hideWeight").value(true))
                .andExpect(jsonPath("$.items[0].totalVolume").value(nullValue()))
                .andExpect(jsonPath("$.items[0].maxWeight").value(nullValue()))
                .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                .andExpect(jsonPath("$.items[0].setCount").value(2));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(10));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
    }

    @Test
    @DisplayName("비공개 피드는 작성자가 아니면 상세·댓글·좋아요가 403 FEED_FORBIDDEN 을 응답한다")
    void privateFeedForbiddenForOthers() throws Exception {
        // given
        UUID me = UUID.randomUUID();
        UUID author = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(me));
        userProfileRepository.save(UserProfileFixture.profile(author));
        saveFollow(me, author);
        Exercise bench = saveBenchPress();
        UUID feedId = saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutIdOf(feedId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(me))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(COMMENT_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId).header(HttpHeaders.AUTHORIZATION, bearer(me)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
    }

    @Test
    @DisplayName("사용자 피드의 비공개는 작성자 본인에게만 보인다")
    void getUserFeedsShowsPrivateOnlyToAuthor() throws Exception {
        // given
        UUID author = UUID.randomUUID();
        UUID follower = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(author));
        userProfileRepository.save(UserProfileFixture.profile(follower));
        userProfileRepository.save(UserProfileFixture.profile(stranger));
        saveFollow(follower, author);
        Exercise bench = saveBenchPress();
        saveBenchFeed(author, bench, FeedVisibility.PUBLIC, false);
        saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

        // when & then
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(jsonPath("$.items.length()").value(2));
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
        mockMvc.perform(get("/api/v1/users/{userId}/feeds", author).header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
    }
}
