package com.fitset.api.social.feed.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.user.BodyWeightHistoryFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.social.follow.Follow;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class FeedApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID 기록(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    @Nested
    class 피드_상세는_운동_기록_상세로_본다 {

        @Test
        void 피드_목록의_workoutId로_기록과_피드를_함께_받는다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(userId, "헬창러"));
            UUID feedId = saveBenchFeed(userId);
            String workoutId = JsonPath.read(mockMvc.perform(get("/api/v1/feeds")
                                    .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                            .andExpect(jsonPath("$.items[0].id").value(feedId.toString()))
                            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8),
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
        void 다른_사람의_공개_피드면_칼로리와_최고_기록을_작성자_기준으로_본다() throws Exception {
            // given
            UUID author = UUID.randomUUID();
            UUID viewer = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(author));
            userProfileRepository.save(UserProfileFixture.profile(viewer));
            bodyWeightHistoryRepository.save(BodyWeightHistoryFixture.bodyWeightHistory(author, "70.0", "2026-07-01T00:00:00Z"));
            UUID feedId = saveBenchFeed(author);

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(viewer)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.calories").value(245))
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                    .andExpect(jsonPath("$.feed.likedByMe").value(false));
        }

        @Test
        void 기록을_수정하면_피드에도_반영된다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(userId));
            Exercise bench = saveBenchPress();
            UUID feedId = saveBenchFeed(userId, bench);

            // when
            mockMvc.perform(put("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "startedAt": "2026-07-03T09:00:00Z",
                                      "endedAt": "2026-07-03T10:05:00Z",
                                      "activeDuration": 1800,
                                      "exercises": [
                                        { "exerciseId": "%s", "sets": [ { "weight": 80, "reps": 5 } ] }
                                      ]
                                    }""".formatted(bench.getId())))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].activeDuration").value(1800))
                    .andExpect(jsonPath("$.items[0].setCount").value(1))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(400.0))
                    .andExpect(jsonPath("$.items[0].maxWeight").value(80.0));
        }

        @Test
        void 기록을_지우면_피드도_사라진다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(userId));
            UUID feedId = saveBenchFeed(userId);
            UUID workoutId = 기록(feedId);

            // when
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_피드_목록을_볼_수_있다 {

        @Test
        void 내_피드와_팔로우한_사용자의_피드를_최신순으로_작성자_좋아요_댓글_수와_함께_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "나"));
            userProfileRepository.save(UserProfileFixture.profile(other, "남"));
            followRepository.save(new Follow(me, other));
            Exercise bench = saveBenchPress();
            UUID olderId = saveBenchFeed(other, bench);
            UUID newerId = saveBenchFeed(me, bench);
            feedLikeRepository.save(new FeedLike(olderId, other));
            feedLikeRepository.save(new FeedLike(olderId, me));
            feedCommentRepository.save(new FeedComment(olderId, me, FeedFixture.COMMENT_CONTENT));

            // when & then
            mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].id").value(newerId.toString()))
                    .andExpect(jsonPath("$.items[0].author.nickname").value("나"))
                    .andExpect(jsonPath("$.items[0].title").value(FeedFixture.BENCH_FEED_TITLE))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(1080.0))
                    .andExpect(jsonPath("$.items[0].primaryMuscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.items[0].likeCount").value(0))
                    .andExpect(jsonPath("$.items[0].likedByMe").value(false))
                    .andExpect(jsonPath("$.items[0].commentCount").value(0))
                    .andExpect(jsonPath("$.items[1].id").value(olderId.toString()))
                    .andExpect(jsonPath("$.items[1].author.nickname").value("남"))
                    .andExpect(jsonPath("$.items[1].likeCount").value(2))
                    .andExpect(jsonPath("$.items[1].likedByMe").value(true))
                    .andExpect(jsonPath("$.items[1].commentCount").value(1))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 피드가_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 페이지를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID author = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(author));
            Exercise bench = saveBenchPress();
            UUID first = saveBenchFeed(author, bench);
            UUID second = saveBenchFeed(author, bench);
            UUID third = saveBenchFeed(author, bench);

            // when & then
            mockMvc.perform(get("/api/v1/feeds").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].id").value(third.toString()))
                    .andExpect(jsonPath("$.items[1].id").value(second.toString()))
                    .andExpect(jsonPath("$.hasNext").value(true));
            mockMvc.perform(get("/api/v1/feeds").param("limit", "2").param("page", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(first.toString()))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/feeds").param("limit", "101")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_피드_상세를_볼_수_있다 {

        @Test
        void 댓글을_작성자_정보와_함께_오래된_순으로_준다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID commenter = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(owner, "글쓴이"));
            userProfileRepository.save(UserProfileFixture.profile(commenter, "댓글러"));
            UUID feedId = saveBenchFeed(owner);
            UUID firstCommentId = feedCommentRepository.save(new FeedComment(feedId, commenter, FeedFixture.COMMENT_CONTENT)).getId();
            UUID secondCommentId = feedCommentRepository.save(new FeedComment(feedId, owner, FeedFixture.COMMENT_CONTENT)).getId();
            feedLikeRepository.save(new FeedLike(feedId, commenter));

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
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
    }

    @Nested
    class 사용자는_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 누르면_204_이고_상세에_반영된다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(owner, "작성자"));
            userProfileRepository.save(UserProfileFixture.profile(me, "나"));
            UUID feedId = saveBenchFeed(owner);

            // when & then
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.likeCount").value(1))
                    .andExpect(jsonPath("$.feed.likedByMe").value(true));
        }

        @Test
        void 두_번_눌러도_하나만_남는다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(owner));
            userProfileRepository.save(UserProfileFixture.profile(me));
            UUID feedId = saveBenchFeed(owner);
            feedLikeRepository.save(new FeedLike(feedId, me));

            // when & then
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.likeCount").value(1));
        }

        @Test
        void 취소하면_204_이고_상세에서_사라진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(owner));
            userProfileRepository.save(UserProfileFixture.profile(me));
            UUID feedId = saveBenchFeed(owner);
            feedLikeRepository.save(new FeedLike(feedId, me));

            // when & then
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.likeCount").value(0))
                    .andExpect(jsonPath("$.feed.likedByMe").value(false));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID feedId = saveBenchFeed(UUID.randomUUID());

            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));

            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_한_사용자의_피드만_모아_볼_수_있다 {

        @Test
        void 그_사용자가_공유한_피드만_최신순으로_준다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID target = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "나"));
            userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));
            Exercise bench = saveBenchPress();
            UUID olderId = saveBenchFeed(target, bench);
            saveBenchFeed(me, bench);
            UUID newerId = saveBenchFeed(target, bench);
            feedLikeRepository.save(new FeedLike(olderId, me));

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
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
        void 공유한_피드가_없으면_빈_배열() throws Exception {
            UUID target = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(target));

            mockMvc.perform(get("/api/v1/users/{userId}/feeds", target)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 사용자가_없으면_404_USER_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }
    }

    @Nested
    class 피드는_팔로우_관계와_공개_범위를_따라_보인다 {

        @Test
        void 팔로우하지_않은_사용자의_피드는_목록에_없다() throws Exception {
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
        void 팔로우한_사용자의_나만_보기는_빠지고_내_나만_보기는_보인다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID friend = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(friend));
            followRepository.save(new Follow(me, friend));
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
        void 기록을_저장할_때_고른_공개_범위와_무게_숨기기가_그대로_읽힌다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            Exercise bench = saveBenchPress();
            UUID feedId = saveBenchFeed(me, bench, FeedVisibility.PRIVATE, true);

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.feed.visibility").value("PRIVATE"))
                    .andExpect(jsonPath("$.feed.hideWeight").value(true))
                    .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
        }

        @Test
        void 무게를_숨긴_피드는_작성자가_아니면_중량이_null() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID friend = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(friend));
            followRepository.save(new Follow(me, friend));
            Exercise bench = saveBenchPress();
            UUID feedId = saveBenchFeed(friend, bench, FeedVisibility.PUBLIC, true);

            // when & then
            mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.items[0].hideWeight").value(true))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(nullValue()))
                    .andExpect(jsonPath("$.items[0].maxWeight").value(nullValue()))
                    .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.items[0].setCount").value(2));
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(nullValue()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(10));
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(60.0));
        }

        @Test
        void 비공개_피드는_작성자가_아니면_상세_댓글_좋아요가_403_FEED_FORBIDDEN() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID author = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me));
            userProfileRepository.save(UserProfileFixture.profile(author));
            followRepository.save(new Follow(me, author));
            Exercise bench = saveBenchPress();
            UUID feedId = saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        }

        @Test
        void 사용자_피드의_비공개는_작성자_본인에게만_보인다() throws Exception {
            // given
            UUID author = UUID.randomUUID();
            UUID follower = UUID.randomUUID();
            UUID stranger = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(author));
            userProfileRepository.save(UserProfileFixture.profile(follower));
            userProfileRepository.save(UserProfileFixture.profile(stranger));
            followRepository.save(new Follow(follower, author));
            Exercise bench = saveBenchPress();
            saveBenchFeed(author, bench, FeedVisibility.PUBLIC, false);
            saveBenchFeed(author, bench, FeedVisibility.PRIVATE, false);

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(jsonPath("$.items.length()").value(2));
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
        }
    }
}
