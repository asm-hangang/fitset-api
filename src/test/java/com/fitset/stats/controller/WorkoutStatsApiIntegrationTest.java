package com.fitset.stats.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.user.UserPersister;
import com.fitset.fixture.workout.WorkoutPersister;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

class WorkoutStatsApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        bench = ExercisePersister.persistBenchPress(em);
    }

    private void 운동을_남긴다(String startedAt) {
        Instant start = Instant.parse(startedAt);
        WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench, start, start.plusSeconds(3900));
    }

    private ResultActions 통계를_조회한다(String from, String to) throws Exception {
        return mockMvc.perform(get("/api/v1/workouts/stats")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                .param("from", from)
                .param("to", to));
    }

    @Nested
    class 사용자는_기간별_운동_통계를_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_기간_총량() throws Exception {
            운동을_남긴다("2026-07-03T09:00:00Z");

            통계를_조회한다("2026-07-01", "2026-07-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.period.from").value("2026-07-01"))
                    .andExpect(jsonPath("$.period.to").value("2026-07-07"))
                    .andExpect(jsonPath("$.workoutCount").value(1))
                    .andExpect(jsonPath("$.workoutDays").value(1))
                    .andExpect(jsonPath("$.totalActiveDuration").value(3600))
                    .andExpect(jsonPath("$.totalSetCount").value(2))
                    .andExpect(jsonPath("$.totalReps").value(18))
                    .andExpect(jsonPath("$.totalVolume").value(1080.00));
        }

        @Test
        void 지운_운동_기록은_통계에_잡히지_않는다() throws Exception {
            Instant start = Instant.parse("2026-07-03T09:00:00Z");
            UUID workoutId = WorkoutPersister.persistBenchWorkoutAt(
                    em, ownerId, null, bench, start, start.plusSeconds(3900));
            WorkoutPersister.deleteWorkout(em, workoutId);

            통계를_조회한다("2026-07-01", "2026-07-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.workoutCount").value(0))
                    .andExpect(jsonPath("$.totalSetCount").value(0))
                    .andExpect(jsonPath("$.muscleDistribution.length()").value(0));
        }

        @Test
        void 부위별_분포가_가중_세트_수_내림차순으로_함께_온다() throws Exception {
            운동을_남긴다("2026-07-03T09:00:00Z");

            통계를_조회한다("2026-07-01", "2026-07-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.muscleDistribution.length()").value(2))
                    .andExpect(jsonPath("$.muscleDistribution[0].name").value("가슴"))
                    .andExpect(jsonPath("$.muscleDistribution[0].setCount").value(2.0))
                    .andExpect(jsonPath("$.muscleDistribution[0].volume").value(1080.00))
                    .andExpect(jsonPath("$.muscleDistribution[1].name").value("삼두"))
                    .andExpect(jsonPath("$.muscleDistribution[1].setCount").value(1.0))
                    .andExpect(jsonPath("$.muscleDistribution[1].volume").value(540.00));
        }

        @Test
        void 기간_안_기록이_없으면_200과_0_총량() throws Exception {
            운동을_남긴다("2026-07-03T09:00:00Z");

            통계를_조회한다("2026-08-01", "2026-08-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.workoutCount").value(0))
                    .andExpect(jsonPath("$.totalVolume").value(0.00))
                    .andExpect(jsonPath("$.muscleDistribution.length()").value(0));
        }

        @Test
        void 체중을_남겼으면_기간_소모_칼로리_합계가_함께_온다() throws Exception {
            UserPersister.persistBodyWeightHistory(em, ownerId, "70", "2026-07-01T00:00:00Z");
            운동을_남긴다("2026-07-03T09:00:00Z");
            운동을_남긴다("2026-07-05T09:00:00Z");

            통계를_조회한다("2026-07-01", "2026-07-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCalories").value(490));
        }

        @Test
        void 체중_기록이_없으면_소모_칼로리는_null() throws Exception {
            운동을_남긴다("2026-07-03T09:00:00Z");

            통계를_조회한다("2026-07-01", "2026-07-07")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCalories").value(nullValue()));
        }
    }

    @Nested
    class 잘못된_기간은_받지_않는다 {

        @Test
        void 시작이_종료보다_뒤면_400_INVALID_REQUEST() throws Exception {
            통계를_조회한다("2026-07-07", "2026-07-01")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 형식이_어긋나면_400_INVALID_REQUEST() throws Exception {
            통계를_조회한다("2026-07", "2026-07-07")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 기간을_주지_않으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/stats")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }
}
