package com.fitset.workout.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.social.FeedPersister;
import com.fitset.fixture.user.UserPersister;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.fixture.workout.WorkoutPersister;
import com.fitset.fixture.workouttemplate.WorkoutTemplatePersister;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class WorkoutApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID 커밋한다(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private String commitBody(UUID exerciseId) {
        return commitBody(null, exerciseId);
    }

    private String commitBody(UUID workoutTemplateId, UUID exerciseId) {
        return """
                {
                  "clientId": "%s",
                  "routineId": %s,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 }
                      ]
                    }
                  ],
                  "feed": { "content": "오운완", "visibility": "PRIVATE", "hideWeight": true }
                }""".formatted(UUID.randomUUID(), workoutTemplateId == null ? "null" : "\"" + workoutTemplateId + "\"", exerciseId);
    }

    @Nested
    class 사용자는_운동_기록을_커밋할_수_있다 {

        @Test
        void 유효한_요청이면_201과_저장된_상세() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5));
        }

        // 커밋 본문이 실제로 남았는지는 돌려받은 식별자로 다시 읽어 본다.
        @Test
        void 커밋한_종목과_세트가_상세로_돌아온다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.pause").value(300))
                    .andExpect(jsonPath("$.activeDuration").value(3600))
                    .andExpect(jsonPath("$.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5))
                    .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(10))
                    .andExpect(jsonPath("$.exercises[0].sets[0].rest").value(90));
        }

        @Test
        void 루틴으로_시작한_운동_기록이면_routineId가_남는다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutTemplateId = WorkoutTemplatePersister.persistChestTemplate(em, userId, bench);
            UUID workoutId = 커밋한다(userId, commitBody(workoutTemplateId, bench.getId()));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(jsonPath("$.routineId").value(workoutTemplateId.toString()));
        }

        @Test
        void 존재하지_않는_routineId면_404_ROUTINE_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID(), bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
        }

        @Test
        void 타인의_routineId여도_201로_시작된다() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutTemplateId = WorkoutTemplatePersister.persistChestTemplate(em, UUID.randomUUID(), bench);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(workoutTemplateId, bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists());
        }

        @Test
        void 존재하지_않는_exerciseId면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void endedAt이_startedAt보다_이르면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId())
                    .replace("\"endedAt\": \"2026-07-03T10:05:00Z\"", "\"endedAt\": \"2026-07-03T08:00:00Z\"");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void activeDuration이_경과_시간을_넘으면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId()).replace("\"activeDuration\": 3600", "\"activeDuration\": 3901");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 앱이_같은_운동_기록을_다시_보내도_하나만_저장된다 {

        private String bodyWith(UUID clientId, UUID exerciseId) {
            return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
        }

        private long 운동_기록_수(UUID userId) {
            em.flush();
            em.clear();
            return em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                    .setParameter("userId", userId)
                    .getSingleResult();
        }

        @Test
        void 같은_clientId면_내용이_달라도_처음_저장한_기록을_201로_돌려준다() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID clientId = UUID.randomUUID();
            UUID workoutId = 커밋한다(userId, bodyWith(clientId, bench.getId()));

            // when & then
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(clientId, bench.getId()).replace("62.5", "100.0")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(workoutId.toString()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5));
            assertThat(운동_기록_수(userId)).isEqualTo(1);
        }

        @Test
        void 다른_사용자가_같은_clientId를_보내면_따로_저장한다() throws Exception {
            // given
            UUID clientId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID otherWorkoutId = 커밋한다(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId(), bodyWith(clientId, bench.getId()));

            // when
            UUID workoutId = 커밋한다(UserPersister.persistProfile(em, UUID.randomUUID()).getUserId(), bodyWith(clientId, bench.getId()));

            // then
            assertThat(workoutId).isNotEqualTo(otherWorkoutId);
        }

        @Test
        void 지운_기록의_clientId면_409_WORKOUT_DELETED() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID clientId = UUID.randomUUID();
            UUID workoutId = 커밋한다(userId, bodyWith(clientId, bench.getId()));
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNoContent());

            // when & then
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(clientId, bench.getId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("WORKOUT_DELETED"));
            assertThat(운동_기록_수(userId)).isEqualTo(1);
        }

        @Test
        void clientId가_없으면_400_INVALID_REQUEST() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId()).replaceFirst("\"clientId\": \"[^\"]+\",", "")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 수정해도_처음_보낸_clientId로_알아본다() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID clientId = UUID.randomUUID();
            UUID workoutId = 커밋한다(userId, bodyWith(clientId, bench.getId()));
            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID(), bench.getId())))
                    .andExpect(status().isNoContent());

            // when
            UUID resentWorkoutId = 커밋한다(userId, bodyWith(clientId, bench.getId()));

            // then
            assertThat(resentWorkoutId).isEqualTo(workoutId);
        }
    }

    @Nested
    class 사용자는_본인_운동_기록_상세를_조회할_수_있다 {

        @Test
        void 본인_운동_기록_상세는_200과_트리_응답() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(workoutId.toString()))
                    .andExpect(jsonPath("$.exercises[0].sets.length()").value(2));
        }

        @Test
        void 타인의_운동_기록이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_운동_기록이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_종목별_세트_기록을_조회할_수_있다 {

        // 기록 시각 내림차순이라 나중에 남긴 세트가 앞에 온다. 최고 기록은 60kg 10회 쪽이다.
        @Test
        void 그_종목의_세트만_최고_기록_표시와_함께_200으로_돌아온다() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Exercise squat = ExercisePersister.persistSquat(em, bench.getEquipmentId());
            WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            WorkoutPersister.persistBenchWorkout(em, ownerId, squat);

            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].createdAt").exists())
                    .andExpect(jsonPath("$.items[0].performedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.items[0].sortOrder").value(1))
                    .andExpect(jsonPath("$.items[0].weight").value(60.00))
                    .andExpect(jsonPath("$.items[0].reps").value(8))
                    .andExpect(jsonPath("$.items[0].oneRepMax").value(76.00))
                    .andExpect(jsonPath("$.items[0].personalRecord").value(false))
                    .andExpect(jsonPath("$.items[1].reps").value(10))
                    .andExpect(jsonPath("$.items[1].oneRepMax").value(80.00))
                    .andExpect(jsonPath("$.items[1].personalRecord").value(true))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 타인의_세트는_섞이지_않는다() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isEmpty());
        }

        @Test
        void page를_올리면_다음_페이지로_이어진다() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench,
                    WorkoutFixture.STARTED_AT.plus(1, ChronoUnit.DAYS),
                    WorkoutFixture.ENDED_AT.plus(1, ChronoUnit.DAYS));

            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .param("page", "0")
                            .param("limit", "2"))
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.hasNext").value(true));

            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .param("page", "1")
                            .param("limit", "2"))
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 존재하지_않는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void limit이_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("limit", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_운동_기록_목록을_조회할_수_있다 {

        @Test
        void 본인_운동_기록만_목록에_최신순으로_반환() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.items[0].pause").value(300))
                    .andExpect(jsonPath("$.items[0].activeDuration").value(3600))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 운동_기록이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_운동_기록을_월별로_볼_수_있다 {

        @Test
        void 달을_주면_그_달_기록만_반환() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            운동_기록을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"));
        }

        @Test
        void 달_안에서도_다음_페이지로_이어_받는다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            운동_기록을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-07-04T09:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z"); // 다른 달은 페이지를 넘겨도 섞이지 않아야 한다

            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07").param("limit", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-04T09:00:00Z"))
                    .andExpect(jsonPath("$.hasNext").value(true));

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07").param("limit", "1")
                            .param("page", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void UTC_로는_전달_말이어도_KST_기준_달로_잡힌다() throws Exception {
            // given — KST 로는 2026년 7월 1일 오전 8시에 한 운동
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            운동_기록을_저장한다(ownerId, bench, "2026-06-30T23:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(1));
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-06")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 달_표기가_어긋나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026년 7월")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_한_달_운동_달력을_조회할_수_있다 {

        @Test
        void 운동한_날만_날짜_오름차순_집계로_반환() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            운동_기록을_저장한다(ownerId, bench, "2026-07-05T09:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-07-03T13:00:00Z");
            운동_기록을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z"); // 다른 달은 빠져야 한다

            // when & then
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].date").value("2026-07-03"))
                    .andExpect(jsonPath("$.items[0].workoutCount").value(2))
                    .andExpect(jsonPath("$.items[0].totalActiveDuration").value(7200))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(2160.0))
                    .andExpect(jsonPath("$.items[1].date").value("2026-07-05"))
                    .andExpect(jsonPath("$.items[1].workoutCount").value(1))
                    .andExpect(jsonPath("$.items[1].totalVolume").value(1080.0));
        }

        @Test
        void 중량_없이_운동한_날의_총_볼륨은_0() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBodyweightWorkoutAt(em, ownerId, bench,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"));

            // when & then
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].workoutCount").value(1))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(0));
        }

        // 날짜를 끊는 기준이 SQL 로 옮겨갔으니 경계도 DB 에 물어 확인한다.
        @Test
        void UTC_로는_전달_말일이어도_KST_날짜로_묶는다() throws Exception {
            // given — KST 로는 7월 1일 오전 8시에 한 운동
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            운동_기록을_저장한다(ownerId, bench, "2026-06-30T23:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].date").value("2026-07-01"));
        }

        @Test
        void 그_달에_운동이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 달을_주지_않으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    private void 운동_기록을_저장한다(UUID ownerId, Exercise exercise, String startedAt) {
        WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, exercise,
                Instant.parse(startedAt), Instant.parse(startedAt).plus(1, ChronoUnit.HOURS));
    }

    @Nested
    class 사용자는_운동_기록_목록을_페이지로_이어_받을_수_있다 {

        @Test
        void 첫_페이지는_limit_만큼_시작_최신순으로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            운동_기록_셋을_저장한다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-05T09:00:00Z"))
                    .andExpect(jsonPath("$.items[1].startedAt").value("2026-07-04T09:00:00Z"))
                    .andExpect(jsonPath("$.hasNext").value(true));
        }

        @Test
        void 다음_페이지_번호를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            운동_기록_셋을_저장한다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("limit", "2").param("page", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void page_가_음수면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("page", "-1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("limit", "0")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        private void 운동_기록_셋을_저장한다(UUID ownerId) {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            for (int day = 0; day < 3; day++) {
                WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench,
                        WorkoutFixture.STARTED_AT.plus(day, ChronoUnit.DAYS),
                        WorkoutFixture.ENDED_AT.plus(day, ChronoUnit.DAYS));
            }
        }
    }

    @Nested
    class 사용자는_운동_기록을_전체_수정할_수_있다 {

        @Test
        void 본인_운동_기록_수정이면_204와_본문_없음() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.exercises[0].sets.length()").value(1))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5));
        }

        @Test
        void 타인의_운동_기록_수정이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_운동_기록이면_404_WORKOUT_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(put("/api/v1/workouts/{workoutId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_운동_기록을_삭제할_수_있다 {

        @Test
        void 타인의_운동_기록_삭제면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 본인_운동_기록_삭제면_204() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 지운_운동_기록은_상세로_읽을_수_없다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            지운다(ownerId, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 지운_운동_기록은_다시_지우거나_고칠_수_없다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            지운다(ownerId, workoutId);

            // when & then
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 지운_운동_기록은_목록_달력_종목_기록_세트_이력에_잡히지_않는다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            지운다(ownerId, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
            mockMvc.perform(get("/api/v1/workouts/exercises/records")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
            mockMvc.perform(get("/api/v1/workouts/exercises/{exerciseId}/sets", bench.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        @Test
        void 지운_운동_기록은_새_기록의_최고_기록_비교에서_빠진다() throws Exception {
            // given
            UUID ownerId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID heavier = 커밋한다(ownerId, commitBody(bench.getId()).replace("62.5", "100.0"));
            지운다(ownerId, heavier);

            // when & then
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
        }

        @Test
        void 지워도_운동_기록과_종목_세트는_남는다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            // when
            지운다(ownerId, workoutId);

            // then
            em.flush();
            em.clear();
            Workout deleted = em.find(Workout.class, workoutId);
            assertThat(deleted.getDeletedAt()).isNotNull();
            assertThat(deleted.getExercises()).hasSize(1);
            assertThat(deleted.getExercises().getFirst().getSets()).hasSize(2);
        }

        @Test
        void 존재하지_않는_운동_기록이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_운동_기록에서_최고_기록을_확인할_수_있다 {

        private String recordBody(UUID exerciseId, String sets) {
            return """
                    {
                      "clientId": "%s",
                      "routineId": null,
                      "startedAt": "2026-07-03T09:00:00Z",
                      "endedAt": "2026-07-03T10:05:00Z",
                      "activeDuration": 3600,
                      "exercises": [ { "exerciseId": "%s", "sets": [ %s ] } ],
                      "feed": { "visibility": "PUBLIC" }
                    }""".formatted(UUID.randomUUID(), exerciseId, sets);
        }

        @Test
        void 커밋_응답의_세트에_이번에_갈아치운_기록이_표시된다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                    .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(83.33));
        }

        @Test
        void 지난_기록을_넘지_못하면_빈_목록이_온다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            커밋한다(userId, recordBody(bench.getId(),
                    """
                            { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(recordBody(bench.getId(),
                                    """
                                            { "weight": 80.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
        }

        @Test
        void 같은_기록을_다시_세워도_신기록은_아니다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String sameSet = """
                    { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""";
            커밋한다(userId, recordBody(bench.getId(), sameSet));

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(recordBody(bench.getId(), sameSet)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
        }

        @Test
        void 맨몸_종목은_중량_없이_기록해도_그대로_돌아온다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Exercise pullUp = ExercisePersister.persistPullUp(em, bench.getEquipmentId());
            UUID workoutId = 커밋한다(userId, recordBody(pullUp.getId(),
                    """
                            { "reps": 15, "rest": 90 }"""));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(15))
                    .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].duration").value(nullValue()))
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
        }

        @Test
        void 상세에서_최고_기록인_세트에_표시가_붙는다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, recordBody(bench.getId(),
                    """
                            { "weight": 60.0, "reps": 10, "duration": 0, "rest": 90 },
                            { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false))
                    .andExpect(jsonPath("$.exercises[0].sets[1].personalRecord").value(true));
        }

        @Test
        void 최고_기록을_쥔_운동을_지우면_같은_기록이_다시_신기록이_된다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNoContent());

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
        }

        @Test
        void 기록을_낮춰_수정하면_최고_기록도_따라_내려간다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, recordBody(bench.getId(),
                    """
                            { "weight": 120.0, "reps": 5, "duration": 0, "rest": 90 }"""));

            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(recordBody(bench.getId(),
                                    """
                                            { "weight": 90.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                    .andExpect(status().isNoContent());

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(recordBody(bench.getId(),
                                    """
                                            { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                    .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(116.67));
        }
    }

    @Nested
    class 사용자는_운동_기록의_소모_칼로리를_볼_수_있다 {

        @Test
        void 운동_시점의_체중으로_계산한다() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UserPersister.persistBodyWeightHistory(em, userId, "70.00", "2026-07-01T00:00:00Z");
            UserPersister.persistBodyWeightHistory(em, userId, "80.00", "2026-07-10T00:00:00Z");

            // when & then
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.calories").value(245));
        }

        @Test
        void 운동_이전_체중이_없으면_가장_오래된_체중으로_계산한다() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UserPersister.persistBodyWeightHistory(em, userId, "70.00", "2026-07-10T00:00:00Z");
            UserPersister.persistBodyWeightHistory(em, userId, "80.00", "2026-07-20T00:00:00Z");
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.calories").value(245));
        }

        @Test
        void 체중_기록이_없으면_null() throws Exception {
            // given
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            // when & then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.calories").value(nullValue()));
        }
    }

    @Nested
    class 사용자는_한_루틴으로_한_기록만_모아_볼_수_있다 {

        @Test
        void 루틴으로_거르면_그_루틴의_기록만_총_볼륨과_함께_최신순으로_준다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID routineId = WorkoutTemplatePersister.persistChestTemplate(em, userId, bench);
            UUID older = WorkoutPersister.persistBenchWorkoutAt(em, userId, routineId, bench,
                    Instant.parse("2026-07-10T09:00:00Z"), Instant.parse("2026-07-10T10:05:00Z"));
            UUID newer = WorkoutPersister.persistBenchWorkoutAt(em, userId, routineId, bench,
                    Instant.parse("2026-07-17T09:00:00Z"), Instant.parse("2026-07-17T10:05:00Z"));
            WorkoutPersister.persistBenchWorkout(em, userId, bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .param("routineId", routineId.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].id").value(newer.toString()))
                    .andExpect(jsonPath("$.items[0].routineName").value("가슴·삼두 루틴 A"))
                    .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(1080.0))
                    .andExpect(jsonPath("$.items[1].id").value(older.toString()))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void 중량이_없는_기록의_총_볼륨은_0() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBodyweightWorkoutAt(
                    em, userId, bench, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].totalVolume").value(0));
        }

        @Test
        void 루틴_없이_한_기록은_루틴_이름이_null() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, userId, bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].routineName").value(nullValue()));
        }
    }

    @Nested
    class 사용자는_종목별_기록_요약을_볼_수_있다 {

        @Test
        void 종목마다_최고_중량_최고_1RM_누적_볼륨_누적_세트를_마지막으로_한_순으로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Exercise squat = ExercisePersister.persistSquat(em, bench.getEquipmentId());
            WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench,
                    Instant.parse("2026-07-03T09:00:00Z"), Instant.parse("2026-07-03T10:05:00Z"));
            WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench,
                    Instant.parse("2026-07-20T09:00:00Z"), Instant.parse("2026-07-20T10:05:00Z"));
            WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, squat,
                    Instant.parse("2026-07-10T09:00:00Z"), Instant.parse("2026-07-10T10:05:00Z"));
            WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts/exercises/records")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.items[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.items[0].maxWeight").value(60.00))
                    .andExpect(jsonPath("$.items[0].maxOneRepMax").value(80.00))
                    .andExpect(jsonPath("$.items[0].totalVolume").value(2160.0))
                    .andExpect(jsonPath("$.items[0].setCount").value(4))
                    .andExpect(jsonPath("$.items[0].lastPerformedAt").value("2026-07-20T09:00:00Z"))
                    .andExpect(jsonPath("$.items[1].exerciseId").value(squat.getId().toString()))
                    .andExpect(jsonPath("$.items[1].setCount").value(2));
        }

        @Test
        void 맨몸_종목은_최고_횟수를_시간_종목은_최고_시간을_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise pullUp = ExercisePersister.persistPullUp(em, ExercisePersister.persistBenchPress(em).getEquipmentId());
            Exercise plank = ExercisePersister.persistPlank(em, pullUp.getEquipmentId());
            Workout workout = new Workout(ownerId, UUID.randomUUID(), null,
                    Instant.parse("2026-07-20T09:00:00Z"), Instant.parse("2026-07-20T10:05:00Z"), 3600);
            WorkoutExercise pullUpSets = workout.addExercise(pullUp.getId());
            pullUpSets.addSet(null, 8, null, 60);
            pullUpSets.addSet(null, 12, null, 60);
            WorkoutExercise plankSets = workout.addExercise(plank.getId());
            plankSets.addSet(null, null, 45, 60);
            plankSets.addSet(null, null, 90, 60);
            em.persist(workout);
            em.flush();
            em.clear();

            // when & then
            mockMvc.perform(get("/api/v1/workouts/exercises/records")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[?(@.exerciseId == '%s')].maxReps", pullUp.getId()).value(contains(12)))
                    .andExpect(jsonPath("$.items[?(@.exerciseId == '%s')].maxWeight", pullUp.getId()).value(contains(nullValue())))
                    .andExpect(jsonPath("$.items[?(@.exerciseId == '%s')].maxDuration", plank.getId()).value(contains(90)))
                    .andExpect(jsonPath("$.items[?(@.exerciseId == '%s')].maxReps", plank.getId()).value(contains(nullValue())));
        }

        @Test
        void 기록이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/exercises/records")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(0));
        }
    }

    @Nested
    class 사용자가_운동_기록을_저장하면_피드가_함께_만들어진다 {

        private List<Feed> 피드() {
            em.flush();
            em.clear();
            return em.createQuery("select f from Feed f", Feed.class).getResultList();
        }

        @Test
        void 요청한_한마디_공개_범위_무게_숨기기로_피드가_만들어진다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);

            // when
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            // then
            assertThat(피드()).singleElement().satisfies(feed -> {
                assertThat(feed.getUserId()).isEqualTo(userId);
                assertThat(feed.getWorkoutId()).isEqualTo(workoutId);
                assertThat(feed.getContent()).isEqualTo("오운완");
                assertThat(feed.getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
                assertThat(feed.isHideWeight()).isTrue();
            });
        }

        @Test
        void 같은_기록을_다시_보내도_피드는_하나다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId());
            UUID workoutId = 커밋한다(userId, body);

            // when
            커밋한다(userId, body);

            // then
            assertThat(피드()).singleElement()
                    .satisfies(feed -> assertThat(feed.getWorkoutId()).isEqualTo(workoutId));
        }

        @Test
        void 프로필이_없으면_404_PROFILE_NOT_FOUND이고_기록도_남지_않는다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            // when
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));

            // then
            assertThat(em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                    .setParameter("userId", userId)
                    .getSingleResult()).isZero();
        }

        @Test
        void 공개_범위가_없으면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId()).replace("\"visibility\": \"PRIVATE\", ", "")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 기록을_지우면_피드도_반응과_함께_지운다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            UUID otherId = UUID.randomUUID();
            UserPersister.persistProfile(em, userId);
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));
            UUID feedId = 피드().getFirst().getId();
            UUID commentId = FeedPersister.persistComment(em, feedId, otherId);
            FeedPersister.persistLike(em, feedId, otherId);
            FeedPersister.persistCommentLike(em, commentId, userId);

            // when
            지운다(userId, workoutId);

            // then
            assertThat(피드()).isEmpty();
            assertThat(em.createQuery("select count(c) from FeedComment c where c.feedId = :feedId", Long.class)
                    .setParameter("feedId", feedId).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(l) from FeedLike l where l.feedId = :feedId", Long.class)
                    .setParameter("feedId", feedId).getSingleResult()).isZero();
            assertThat(em.createQuery("select count(l) from FeedCommentLike l where l.feedId = :feedId", Long.class)
                    .setParameter("feedId", feedId).getSingleResult()).isZero();
        }
    }

    private void 지운다(UUID ownerId, UUID workoutId) throws Exception {
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    private Instant 수정_시각(UUID workoutId) {
        em.flush();
        em.clear();
        return em.find(Workout.class, workoutId).getUpdatedAt();
    }

    @Nested
    class 앱은_바뀐_운동_기록만_이어_받을_수_있다 {

        @Test
        void 목록_항목에_수정_시각이_온다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items[0].updatedAt").value(수정_시각(workoutId).toString()))
                    .andExpect(jsonPath("$.items[0].deletedAt").value(nullValue()));
        }

        @Test
        void updatedSince를_주면_그_뒤에_바뀐_기록만_수정_시각_오름차순으로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID first = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            UUID second = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            Instant since = 수정_시각(WorkoutPersister.persistBenchWorkout(em, ownerId, bench));
            고친다(ownerId, second, bench);
            고친다(ownerId, first, bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("updatedSince", since.toString())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", contains(second.toString(), first.toString())));
        }

        @Test
        void 세트만_고쳐도_바뀐_기록으로_잡힌다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            Instant since = 수정_시각(workoutId);

            // when
            고친다(ownerId, workoutId, bench);

            // then
            assertThat(수정_시각(workoutId)).isAfter(since);
        }

        @Test
        void updatedSince를_주면_지운_기록도_삭제_시각과_함께_온다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
            Instant since = 수정_시각(workoutId);
            지운다(ownerId, workoutId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("updatedSince", since.toString())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(workoutId.toString()))
                    .andExpect(jsonPath("$.items[0].deletedAt").isNotEmpty());
        }

        @Test
        void 타인의_기록은_섞이지_않는다() throws Exception {
            // given
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutPersister.persistBenchWorkout(em, UUID.randomUUID(), bench);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("updatedSince", "2026-01-01T00:00:00Z")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(jsonPath("$.items.length()").value(0));
        }

        private void 고친다(UUID ownerId, UUID workoutId, Exercise exercise) throws Exception {
            mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(exercise.getId())))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    class 사용자는_워치_심박_요약을_기록과_함께_남길_수_있다 {

        private String bars(int count) {
            return String.join(", ", Collections.nCopies(count, "{ \"min\": 120, \"max\": 150 }"));
        }

        private String heartRateBody(UUID exerciseId, String bars, String zoneSeconds, String hideHeartRate) {
            return """
                    {
                      "clientId": "%s",
                      "startedAt": "2026-07-03T09:00:00Z",
                      "endedAt": "2026-07-03T10:05:00Z",
                      "activeDuration": 3600,
                      "exercises": [
                        { "exerciseId": "%s", "sets": [ { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 } ] }
                      ],
                      "heartRate": {
                        "averageBpm": 135,
                        "maxBpm": 190,
                        "bars": [%s],
                        "zoneSeconds": [%s]
                      },
                      "feed": { "content": null, "visibility": "PUBLIC", "hideWeight": false, "hideHeartRate": %s }
                    }""".formatted(UUID.randomUUID(), exerciseId, bars, zoneSeconds, hideHeartRate);
        }

        @Test
        void 심박_요약을_보내면_상세에_그대로_돌아온다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(heartRateBody(bench.getId(), bars(39) + ", null", "0, 600, 1800, 900, 300", "false")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.heartRate.averageBpm").value(135))
                    .andExpect(jsonPath("$.heartRate.maxBpm").value(190))
                    .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                    .andExpect(jsonPath("$.heartRate.bars[0].min").value(120))
                    .andExpect(jsonPath("$.heartRate.bars[0].max").value(150))
                    .andExpect(jsonPath("$.heartRate.bars[39]").value(nullValue()))
                    .andExpect(jsonPath("$.heartRate.zoneSeconds[2]").value(1800))
                    .andExpect(jsonPath("$.feed.hideHeartRate").value(false));
        }

        @Test
        void 워치_없이_한_운동이면_heartRate_가_null() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = 커밋한다(userId, commitBody(bench.getId()));

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.heartRate").value(nullValue()));
        }

        @Test
        void 막대가_40개가_아니면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(heartRateBody(bench.getId(), bars(39), "0, 600, 1800, 900, 300", "false")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 구간이_5개가_아니면_400_INVALID_REQUEST() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(heartRateBody(bench.getId(), bars(40), "0, 600, 1800, 900", "false")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 심박_숨기기를_비우면_기본으로_숨긴다() throws Exception {
            UUID userId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = heartRateBody(bench.getId(), bars(40), "0, 600, 1800, 900, 300", "false")
                    .replace(", \"hideHeartRate\": false", "");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                    .andExpect(jsonPath("$.heartRate.averageBpm").value(135));
        }

        @Test
        void 심박을_숨긴_글은_작성자가_아니면_heartRate_가_null() throws Exception {
            UUID ownerId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkoutWithHeartRate(em, ownerId, bench, true);

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                    .andExpect(jsonPath("$.heartRate").value(nullValue()));
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                    .andExpect(jsonPath("$.heartRate.maxBpm").value(WorkoutFixture.MAX_BPM));
        }

        @Test
        void 숨기지_않은_글은_다른_사용자에게_최대_심박_없이_보인다() throws Exception {
            UUID ownerId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkoutWithHeartRate(em, ownerId, bench, false);

            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.feed.hideHeartRate").value(false))
                    .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                    .andExpect(jsonPath("$.heartRate.maxBpm").value(nullValue()))
                    .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                    .andExpect(jsonPath("$.heartRate.zoneSeconds.length()").value(5));
        }

        @Test
        void 기록을_지우면_심박_요약은_바로_지워진다() throws Exception {
            // given
            UUID ownerId = UserPersister.persistProfile(em, UUID.randomUUID()).getUserId();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            UUID workoutId = WorkoutPersister.persistBenchWorkoutWithHeartRate(em, ownerId, bench, true);

            // when
            지운다(ownerId, workoutId);

            // then
            em.flush();
            em.clear();
            assertThat(em.find(Workout.class, workoutId).getDeletedAt()).isNotNull();
            assertThat(em.createQuery("select count(h) from WorkoutHeartRate h where h.workoutId = :workoutId", Long.class)
                    .setParameter("workoutId", workoutId)
                    .getSingleResult()).isZero();
        }
    }
}
