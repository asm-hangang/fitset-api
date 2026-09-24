package com.fitset.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.fitset.social.domain.FeedVisibility;
import com.fitset.fixture.workout.WorkoutPersister;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class FeedApiIntegrationTest extends ApiIntegrationTestSupport {

    private static final String COMMENT_BODY = """
            { "content": "축하해요!" }""";

    private String shareBody(UUID workoutId) {
        return """
                { "workoutId": "%s" }""".formatted(workoutId);
    }

    private UUID 공유한다(UUID userId, UUID workoutId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/feeds")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shareBody(workoutId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.feedId"));
    }

    @Nested
    class 사용자는_운동_기록을_피드에_공유할_수_있다 {

        @Test
        void 본인_기록이면_201과_만들어진_식별자만_응답() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, userId, bench);

            // when & then
            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(workoutId)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.feedId").exists())
                    .andExpect(jsonPath("$.title").doesNotExist());
        }

        @Test
        void 공유한_피드는_기록의_스냅샷으로_읽힌다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId, "헬창러");
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, userId, bench);
            UUID feedId = 공유한다(userId, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.author.nickname").value("헬창러"))
                    .andExpect(jsonPath("$.title").value(FeedFixture.BENCH_FEED_TITLE))
                    .andExpect(jsonPath("$.startedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.activeDuration").value(3600))
                    .andExpect(jsonPath("$.totalVolume").value(1080.0))
                    .andExpect(jsonPath("$.primaryMuscles.length()").value(1))
                    .andExpect(jsonPath("$.primaryMuscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.primaryMuscles[0].muscleId").exists())
                    .andExpect(jsonPath("$.secondaryMuscles[0].name").value("삼두"))
                    .andExpect(jsonPath("$.likeCount").value(0))
                    .andExpect(jsonPath("$.likedByMe").value(false))
                    .andExpect(jsonPath("$.comments.length()").value(0));
        }

        @Test
        void 기록을_지워도_피드는_그대로_남는다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, userId, bench);
            UUID feedId = 공유한다(userId, workoutId);
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNoContent());

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value(FeedFixture.BENCH_FEED_TITLE));
        }

        @Test
        void 이미_공유한_기록이면_409_FEED_ALREADY_EXISTS() throws Exception {
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, userId, bench);
            공유한다(userId, workoutId);

            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(workoutId)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("FEED_ALREADY_EXISTS"));
        }

        @Test
        void 타인의_기록이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID othersWorkoutId = WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(othersWorkoutId)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_기록이면_404_WORKOUT_NOT_FOUND() throws Exception {
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);

            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void workoutId_가_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/feeds")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(shareBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(feedId.toString()))
                    .andExpect(jsonPath("$.author.nickname").value("글쓴이"))
                    .andExpect(jsonPath("$.likeCount").value(1))
                    .andExpect(jsonPath("$.likedByMe").value(true))
                    .andExpect(jsonPath("$.comments.length()").value(2))
                    .andExpect(jsonPath("$.comments[0].id").value(firstCommentId.toString()))
                    .andExpect(jsonPath("$.comments[0].author.nickname").value("댓글러"))
                    .andExpect(jsonPath("$.comments[0].content").value("축하해요!"))
                    .andExpect(jsonPath("$.comments[1].id").value(secondCommentId.toString()))
                    .andExpect(jsonPath("$.comments[1].author.nickname").value("글쓴이"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/feeds/{feedId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_본인_피드를_삭제할_수_있다 {

        @Test
        void 댓글과_좋아요가_있어도_함께_지워진다() throws Exception {
            // given
            UUID owner = UUID.randomUUID();
            UUID feedId = FeedPersister.persistBenchFeed(em, owner);
            FeedPersister.persistComment(em, feedId, UUID.randomUUID());
            FeedPersister.persistLike(em, feedId, UUID.randomUUID());

            // when
            mockMvc.perform(delete("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNoContent());

            // then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(owner)))
                    .andExpect(status().isNotFound());
            assertThat(em.createQuery("select count(c) from FeedComment c where c.feedId = :feedId", Long.class)
                    .setParameter("feedId", feedId).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(l) from FeedLike l where l.feedId = :feedId", Long.class)
                    .setParameter("feedId", feedId).getSingleResult()).isZero();
        }

        @Test
        void 타인의_피드면_403_FEED_FORBIDDEN() throws Exception {
            UUID feedId = FeedPersister.persistBenchFeed(em, UUID.randomUUID());

            mockMvc.perform(delete("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FEED_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_피드면_404_FEED_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(commenter)))
                    .andExpect(jsonPath("$.comments.length()").value(0));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(1))
                    .andExpect(jsonPath("$.likedByMe").value(true));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(1));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.likeCount").value(0))
                    .andExpect(jsonPath("$.likedByMe").value(false));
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
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.FOLLOWERS, false);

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
            UUID friendFollowersOnly = FeedPersister.persistBenchFeed(
                    em, friend, bench, FeedVisibility.FOLLOWERS, false);
            UUID myPrivate = FeedPersister.persistBenchFeed(em, me, bench, FeedVisibility.PRIVATE, false);

            // when & then
            mockMvc.perform(get("/api/v1/feeds").header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].id").value(myPrivate.toString()))
                    .andExpect(jsonPath("$.items[1].id").value(friendFollowersOnly.toString()));
        }

        @Test
        void 공유_옵션을_담아_올리면_그대로_읽힌다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, me, bench);
            String response = mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "workoutId": "%s",
                                      "content": "벤치 60kg 처음 성공했어요",
                                      "visibility": "FOLLOWERS",
                                      "hideWeight": true
                                    }""".formatted(workoutId)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            UUID feedId = UUID.fromString(JsonPath.read(response, "$.feedId"));

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").value("벤치 60kg 처음 성공했어요"))
                    .andExpect(jsonPath("$.visibility").value("FOLLOWERS"))
                    .andExpect(jsonPath("$.hideWeight").value(true))
                    .andExpect(jsonPath("$.exerciseCount").value(1))
                    .andExpect(jsonPath("$.setCount").value(2))
                    .andExpect(jsonPath("$.totalVolume").value(1080.0))
                    .andExpect(jsonPath("$.maxWeight").value(60.0));
        }

        @Test
        void 옵션을_비우면_전체_공개로_무게를_보이게_올린다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = 공유한다(me, WorkoutPersister.persistBenchWorkout(em, me, bench));

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.content").value(nullValue()))
                    .andExpect(jsonPath("$.visibility").value("PUBLIC"))
                    .andExpect(jsonPath("$.hideWeight").value(false));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(friend)))
                    .andExpect(jsonPath("$.totalVolume").value(1080.0));
        }

        @Test
        void 팔로워만_피드는_팔로워가_아니면_상세_댓글_좋아요가_403_FEED_FORBIDDEN() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.FOLLOWERS, false);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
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
        void 팔로워만_피드는_팔로워면_상세를_볼_수_있다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UUID author = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UserPersister.persistProfile(em, author);
            FollowPersister.persistFollow(em, me, author);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID feedId = FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.FOLLOWERS, false);

            // when & then
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isOk());
        }

        @Test
        void 사용자_피드는_관계에_따라_보이는_공개_범위가_다르다() throws Exception {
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
            FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.FOLLOWERS, false);
            FeedPersister.persistBenchFeed(em, author, bench, FeedVisibility.PRIVATE, false);

            // when & then
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(author)))
                    .andExpect(jsonPath("$.items.length()").value(3));
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(follower)))
                    .andExpect(jsonPath("$.items.length()").value(2));
            mockMvc.perform(get("/api/v1/users/{userId}/feeds", author)
                            .header(HttpHeaders.AUTHORIZATION, bearer(stranger)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].visibility").value("PUBLIC"));
        }

        @Test
        void 한마디가_500자를_넘으면_400_INVALID_REQUEST() throws Exception {
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);

            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer(me))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "workoutId": "%s", "content": "%s" }"""
                                    .formatted(UUID.randomUUID(), "가".repeat(501))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.comments[0].likeCount").value(2))
                    .andExpect(jsonPath("$.comments[0].likedByMe").value(true));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.comments[0].likeCount").value(1));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.comments[0].likeCount").value(0))
                    .andExpect(jsonPath("$.comments[0].likedByMe").value(false));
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
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(jsonPath("$.comments.length()").value(0));
        }

        @Test
        void 댓글_좋아요가_있어도_피드를_지울_수_있다() throws Exception {
            // given
            UUID me = UUID.randomUUID();
            UserPersister.persistProfile(em, me);
            UUID feedId = FeedPersister.persistBenchFeed(em, me);
            UUID commentId = FeedPersister.persistComment(em, feedId, me);
            FeedPersister.persistCommentLike(em, commentId, me);

            // when & then
            mockMvc.perform(delete("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNoContent());
            mockMvc.perform(get("/api/v1/feeds/{feedId}", feedId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(me)))
                    .andExpect(status().isNotFound());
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
