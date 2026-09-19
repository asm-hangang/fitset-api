package com.fitset.workout.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class PersonalRecordApiIntegrationTest extends ApiIntegrationTestSupport {

    private void 커밋한다(UUID userId, UUID exerciseId, String sets) throws Exception {
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "routineId": null,
                                  "startedAt": "2026-07-03T09:00:00Z",
                                  "endedAt": "2026-07-03T10:05:00Z",
                                  "activeDuration": 3600,
                                  "exercises": [ { "exerciseId": "%s", "sets": [ %s ] } ]
                                }""".formatted(exerciseId, sets)))
                .andExpect(status().isCreated());
    }

    @Nested
    class 사용자는_종목별_최고_기록을_조회할_수_있다 {

        @Test
        void 기록한_적이_있으면_추정_1RM_과_실제_1RM_이_함께_온다() throws Exception {
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            커밋한다(userId, bench.id(), """
                    { "weight": 100.0, "reps": 1, "duration": 0, "rest": 90 },
                    { "weight": 80.0, "reps": 10, "duration": 0, "rest": 90 }""");

            mockMvc.perform(get("/api/v1/exercises/{exerciseId}/personal-record", bench.id())
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.data.weight").value(80.0))
                    .andExpect(jsonPath("$.data.reps").value(10))
                    .andExpect(jsonPath("$.data.estimatedOneRepMax").value(106.67))
                    .andExpect(jsonPath("$.data.oneRepMax").value(100.0))
                    .andExpect(jsonPath("$.data.workoutId").exists());
        }

        // 아직 해 본 적 없는 종목은 실패가 아니다.
        @Test
        void 기록한_적이_없으면_200과_빈_data() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(get("/api/v1/exercises/{exerciseId}/personal-record", bench.id())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }

        @Test
        void 남의_기록은_보이지_않는다() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            커밋한다(UUID.randomUUID(), bench.id(), """
                    { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""");

            mockMvc.perform(get("/api/v1/exercises/{exerciseId}/personal-record", bench.id())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }

        @Test
        void 없는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/exercises/{exerciseId}/personal-record", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }
    }
}
