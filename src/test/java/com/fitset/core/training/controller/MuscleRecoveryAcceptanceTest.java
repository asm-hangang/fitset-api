package com.fitset.core.training.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("근육 회복도 관련 기능")
class MuscleRecoveryAcceptanceTest extends AcceptanceTestSupport {

    private UUID ownerId;
    private Exercise bench;

    @BeforeEach
    void setUp() {
        ownerId = userRepository.save(UserFixture.userEntity()).getId();
        bench = saveBenchPress();
    }

    private void finishWorkoutJustNow() {
        Instant end = Instant.now().minusSeconds(60);
        workoutRepository.save(
                WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId(), end.minusSeconds(3900), end));
    }

    private ResultActions requestRecovery() throws Exception {
        return mockMvc.perform(get("/api/v1/muscles/recovery").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)));
    }

    @Test
    @DisplayName("기록이 없으면 200과 전 부위 100 을 응답한다")
    void getRecoveryWhenEmpty() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId));

        requestRecovery()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].recoveryRate").value(100))
                .andExpect(jsonPath("$.items[0].readyAt").doesNotExist());
    }

    @Test
    @DisplayName("지운 운동 기록은 회복도에 잡히지 않는다")
    void recoveryExcludesDeletedWorkout() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        Instant end = Instant.now().minusSeconds(60);
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId(), end.minusSeconds(3900), end))
                .getId();
        workoutRepository.findByIdAndDeletedAtIsNull(workoutId).orElseThrow().deleteBy(ownerId, Instant.now());

        requestRecovery()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].recoveryRate").value(100))
                .andExpect(jsonPath("$.items[1].recoveryRate").value(100));
    }

    @Test
    @DisplayName("방금 끝낸 운동의 부위가 회복도가 낮아 먼저 온다")
    void getRecoveryAfterWorkout() throws Exception {
        userProfileRepository.save(UserProfileFixture.profile(ownerId));
        finishWorkoutJustNow();

        requestRecovery()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("가슴"))
                .andExpect(jsonPath("$.items[0].recoveryRate").value(86))
                .andExpect(jsonPath("$.items[0].readyAt").exists())
                .andExpect(jsonPath("$.items[1].name").value("삼두"))
                .andExpect(jsonPath("$.items[1].recoveryRate").value(93));
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/muscles/recovery")).andExpect(status().isUnauthorized());
    }
}
