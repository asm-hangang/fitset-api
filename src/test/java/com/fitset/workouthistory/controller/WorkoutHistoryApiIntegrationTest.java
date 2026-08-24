package com.fitset.workouthistory.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workouttemplate.WorkoutTemplatePersister;
import com.fitset.fixture.workouthistory.WorkoutHistoryPersister;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.fitset.workouthistory.domain.WorkoutHistory;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class WorkoutHistoryApiIntegrationTest extends ApiIntegrationTestSupport {

    private String commitBody(UUID exerciseId) {
        return commitBody(null, exerciseId);
    }

    private String commitBody(UUID workoutTemplateId, UUID exerciseId) {
        return """
                {
                  "routineId": %s,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "pauseSeconds": 300,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "weight": 62.5, "reps": 10, "durationSeconds": 45, "restSeconds": 90 }
                      ]
                    }
                  ]
                }""".formatted(workoutTemplateId == null ? "null" : "\"" + workoutTemplateId + "\"", exerciseId);
    }

    @Nested
    class 사용자는_세션을_커밋할_수_있다 {

        @Test
        void 유효한_요청이면_201과_상세_트리_응답() throws Exception {
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(header().string(HttpHeaders.LOCATION,
                            org.hamcrest.Matchers.containsString("/api/v1/workouts/")))
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.pauseSeconds").value(300))
                    .andExpect(jsonPath("$.data.activeDurationSeconds").value(3600))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].weight").value(62.5))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].reps").value(10))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].restSeconds").value(90));
        }

        @Test
        void 루틴으로_시작한_세션이면_routineId가_응답에_담긴다() throws Exception {
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutTemplate workoutTemplate = WorkoutTemplatePersister.persistChestTemplate(em, userId, bench);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(workoutTemplate.getId(), bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.routineId").value(workoutTemplate.getId().toString()));
        }

        @Test
        void 존재하지_않는_routineId면_404_ROUTINE_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID(), bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_NOT_FOUND"));
        }

        @Test
        void 타인의_routineId여도_201로_시작된다() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutTemplate workoutTemplate = WorkoutTemplatePersister.persistChestTemplate(em, UUID.randomUUID(), bench);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(workoutTemplate.getId(), bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.routineId").value(workoutTemplate.getId().toString()));
        }

        @Test
        void 존재하지_않는_exerciseId면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void endedAt이_startedAt보다_이르면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId())
                    .replace("\"endedAt\": \"2026-07-03T10:05:00Z\"", "\"endedAt\": \"2026-07-03T08:00:00Z\"");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void pauseSeconds가_경과_시간을_넘으면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId()).replace("\"pauseSeconds\": 300", "\"pauseSeconds\": 3901");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_세션_상세를_조회할_수_있다 {

        @Test
        void 본인_세션_상세는_200과_트리_응답() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(workoutHistory.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].sets.length()").value(2));
        }

        @Test
        void 타인의_세션이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_세션_목록을_조회할_수_있다 {

        @Test
        void 본인_세션만_목록에_최신순으로_반환() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);
            WorkoutHistoryPersister.persistBenchHistory(em, UUID.randomUUID(), bench);

            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.data.items[0].pauseSeconds").value(300))
                    .andExpect(jsonPath("$.data.items[0].activeDurationSeconds").value(3600));
        }

        @Test
        void 세션이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_세션을_전체_수정할_수_있다 {

        @Test
        void 본인_세션_수정이면_200과_교체된_상세() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(workoutHistory.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].sets.length()").value(1))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].weight").value(62.5));
        }

        @Test
        void 타인의_세션_수정이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_세션을_삭제할_수_있다 {

        @Test
        void 타인의_세션_삭제면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 본인_세션_삭제면_204() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }
    }
}
