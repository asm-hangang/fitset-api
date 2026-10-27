package com.fitset.api.recovery.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.workout.WorkoutPersister;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.fixture.user.UserPersister;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

class MuscleRecoveryApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = UserPersister.persistUser(em);
        bench = ExercisePersister.persistBenchPress(em);
    }

    private void 방금_운동을_마친다() {
        Instant end = Instant.now().minusSeconds(60);
        WorkoutPersister.persistBenchWorkoutAt(em, ownerId, null, bench, end.minusSeconds(3900), end);
    }

    private ResultActions 회복도를_조회한다() throws Exception {
        return mockMvc.perform(get("/api/v1/muscles/recovery")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
    }

    @Nested
    class 사용자는_부위별_회복도를_조회할_수_있다 {

        @Test
        void 기록이_없으면_200과_전_부위_100() throws Exception {
            UserPersister.persistProfile(em, ownerId);

            회복도를_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].recoveryRate").value(100))
                    .andExpect(jsonPath("$.items[0].readyAt").doesNotExist());
        }

        @Test
        void 지운_운동_기록은_회복도에_잡히지_않는다() throws Exception {
            UserPersister.persistProfile(em, ownerId);
            Instant end = Instant.now().minusSeconds(60);
            UUID workoutId = WorkoutPersister.persistBenchWorkoutAt(
                    em, ownerId, null, bench, end.minusSeconds(3900), end);
            WorkoutPersister.deleteWorkout(em, workoutId);

            회복도를_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].recoveryRate").value(100))
                    .andExpect(jsonPath("$.items[1].recoveryRate").value(100));
        }

        @Test
        void 방금_끝낸_운동의_부위가_회복도가_낮아_먼저_온다() throws Exception {
            UserPersister.persistProfile(em, ownerId);
            방금_운동을_마친다();

            회복도를_조회한다()
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].name").value("가슴"))
                    .andExpect(jsonPath("$.items[0].recoveryRate").value(86))
                    .andExpect(jsonPath("$.items[0].readyAt").exists())
                    .andExpect(jsonPath("$.items[1].name").value("삼두"))
                    .andExpect(jsonPath("$.items[1].recoveryRate").value(93));
        }
    }

    @Nested
    class 회복도는_본인만_조회할_수_있다 {

        @Test
        void 온보딩_전이면_404_PROFILE_NOT_FOUND() throws Exception {
            회복도를_조회한다()
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/muscles/recovery"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
