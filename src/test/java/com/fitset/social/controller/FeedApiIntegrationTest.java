package com.fitset.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.social.BlockPersister;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.social.FeedPersister;
import com.fitset.fixture.social.FollowPersister;
import com.fitset.fixture.user.UserPersister;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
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
            UserPersister.persistProfile(em, userId, "헬창러");
            UUID feedId = FeedPersister.persistBenchFeed(em, userId);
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
            UserPersister.persistProfile(em, author);
            UserPersister.persistProfile(em, viewer);
            UserPersister.persistBodyWeightHistory(em, author, "70.0", "2026-07-01T00:00:00Z");
            UUID feedId = FeedPersister.persistBenchFeed(em, author);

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
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, userId, bench);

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
            UserPersister.persistProfile(em, userId);
            UUID feedId = FeedPersister.persistBenchFeed(em, userId);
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
            UserPersister.persistProfile(em, me, "나");
            UserPersister.persistProfile(em, other, "남");
            FollowPersister.persistFollow(em, me, other);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID olderId = FeedPersister.persistBenchFeed(em, other, bench);
            UUID newerId = FeedPersister.persistBenchFeed(em, me, bench);
            FeedPersister.persistLike(em, olderId, other);
            FeedPersister.persistLike(em, olderId, me);
            FeedPersister.persistComment(em, olderId, me);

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
            UserPersister.persistProfile(em, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID first = FeedPersister.persistBenchFeed(em, author, bench);
            UUID second = FeedPersister.persistBenchFeed(em, author, bench);
            UUID third = FeedPersister.persistBenchFeed(em, author, bench);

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
            UserPersister.persistProfile(em, owner, "글쓴이");
            UserPersister.persistProfile(em, commenter, "댓글러");
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID firstCommentId = FeedPersister.persistComment(em, feedId, commenter);
            UUID secondCommentId = FeedPersister.persistComment(em, feedId, owner);
            FeedPersister.persistLike(em, feedId, commenter);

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
    class 사용자는_댓글을_달_수_있다 {

        @Test
        void 프로필이_있으면_201과_만들어진_식별자만_응답() throws Exception {
            // given
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, commenter);
            UUID feedId = FeedPersister.persistBenchFeed(em, UUID.randomUUID());

            // when & then
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.commentId").exists());
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID feedId = FeedPersister.persistBenchFeed(em, UUID.randomUUID());

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            UUID commenter = UUID.randomUUID();
            UserPersister.persistProfile(em, commenter);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(COMMENT_BODY))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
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
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, commenter);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID commentId = FeedPersister.persistComment(em, feedId, commenter);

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
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            UUID commentId = FeedPersister.persistComment(em, feedId, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 제3자면_403_COMMENT_FORBIDDEN() throws Exception {
            UUID feedId = FeedPersister.persistBenchFeed(em, UUID.randomUUID());
            UUID commentId = FeedPersister.persistComment(em, feedId, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("COMMENT_FORBIDDEN"));
        }

        @Test
        void 다른_피드의_댓글이면_404_COMMENT_NOT_FOUND() throws Exception {
            UUID owner = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner, bench);
            UUID otherFeedId = FeedPersister.persistBenchFeed(em, owner, bench);
            UUID commentId = FeedPersister.persistComment(em, otherFeedId, owner);

            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 누르면_204_이고_상세에_반영된다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "작성자");
            UserPersister.persistProfile(em, me, "나");
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);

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
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            FeedPersister.persistLike(em, feedId, me);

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
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            FeedPersister.persistLike(em, feedId, me);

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
            UUID feedId = FeedPersister.persistBenchFeed(em, UUID.randomUUID());

            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_피드에_좋아요를_누른_사람을_볼_수_있다 {

        @Test
        void 최근_누른_순으로_팔로워_수와_내_팔로우_여부를_함께_준다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            UserPersister.persistProfile(em, owner, "작성자");
            UserPersister.persistProfile(em, me, "나");
            UserPersister.persistProfile(em, first, "먼저");
            UserPersister.persistProfile(em, second, "나중");
            FollowPersister.persistFollow(em, me, first);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            FeedPersister.persistLike(em, feedId, first);
            FeedPersister.persistLike(em, feedId, second);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].nickname").value("나중"))
                    .andExpect(jsonPath("$.items[0].followedByMe").value(false))
                    .andExpect(jsonPath("$.items[1].userId").value(first.toString()))
                    .andExpect(jsonPath("$.items[1].followerCount").value(1))
                    .andExpect(jsonPath("$.items[1].followedByMe").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 나와_차단_관계인_사용자는_빠진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID me = UUID.randomUUID();
            UUID blockedByMe = UUID.randomUUID();
            UUID blockingMe = UUID.randomUUID();
            UserPersister.persistProfile(em, owner);
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, blockedByMe);
            UserPersister.persistProfile(em, blockingMe);
            BlockPersister.persistBlock(em, me, blockedByMe);
            BlockPersister.persistBlock(em, blockingMe, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            FeedPersister.persistLike(em, feedId, blockedByMe);
            FeedPersister.persistLike(em, feedId, blockingMe);
            FeedPersister.persistLike(em, feedId, owner);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].userId").value(owner.toString()));
        }

        @Test
        void 좋아요가_없으면_빈_배열() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);

            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 공개_범위_밖_피드면_403_FEED_FORBIDDEN() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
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
            UserPersister.persistProfile(em, me, "나");
            UserPersister.persistProfile(em, target, "이주한");
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID olderId = FeedPersister.persistBenchFeed(em, target, bench);
            FeedPersister.persistBenchFeed(em, me, bench);
            UUID newerId = FeedPersister.persistBenchFeed(em, target, bench);
            FeedPersister.persistLike(em, olderId, me);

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
            UserPersister.persistProfile(em, target);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, stranger);
            FeedPersister.persistBenchFeed(em, stranger);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, friend);
            FollowPersister.persistFollow(em, me, friend);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            FeedPersister.persistBenchFeed(em, friend, bench, FeedVisibility.PRIVATE, false);
            UUID friendPublic = FeedPersister.persistBenchFeed(em, friend, bench, FeedVisibility.PUBLIC, false);
            UUID myPrivate = FeedPersister.persistBenchFeed(em, me, bench, FeedVisibility.PRIVATE, false);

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
            UserPersister.persistProfile(em, me);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, me, bench, FeedVisibility.PRIVATE, true);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, friend);
            FollowPersister.persistFollow(em, me, friend);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, friend, bench, FeedVisibility.PUBLIC, true);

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
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, author);
            FollowPersister.persistFollow(em, me, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);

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
            UserPersister.persistProfile(em, author);
            UserPersister.persistProfile(em, follower);
            UserPersister.persistProfile(em, stranger);
            FollowPersister.persistFollow(em, follower, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PUBLIC, false);
            FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);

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

    @Nested
    class 사용자는_댓글에_좋아요를_누르고_취소할_수_있다 {

        @Test
        void 누르면_204_이고_상세의_댓글에_반영된다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID other = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, other);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);
            UUID commentId = FeedPersister.persistComment(em, feedId, other);
            FeedPersister.persistCommentLike(em, commentId, other);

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
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);
            UUID commentId = FeedPersister.persistComment(em, feedId, me);
            FeedPersister.persistCommentLike(em, commentId, me);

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
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);
            UUID commentId = FeedPersister.persistComment(em, feedId, me);
            FeedPersister.persistCommentLike(em, commentId, me);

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
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);
            UUID commentId = FeedPersister.persistComment(em, feedId, me);
            FeedPersister.persistCommentLike(em, commentId, me);

            // when & then
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", 기록(feedId))
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.feed.comments.length()").value(0));
        }

        @Test
        void 다른_피드의_댓글이면_404_COMMENT_NOT_FOUND() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, me, bench);
            UUID otherFeedId = FeedPersister.persistBenchFeed(em, me, bench);
            UUID commentId = FeedPersister.persistComment(em, otherFeedId, me);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
        }

        @Test
        void 공개_범위_밖_피드의_댓글이면_403_FEED_FORBIDDEN() throws Exception {
            UUID me = UUID.randomUUID();
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);
            UUID commentId = FeedPersister.persistComment(em, feedId, author);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, author);
            UUID feedId = FeedPersister.persistBenchFeed(em, author);
            UUID commentId = FeedPersister.persistComment(em, feedId, author);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", feedId, commentId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }
    }
}
