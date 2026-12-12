package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.fixture.training.WorkoutFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("운동 기록 동기화")
class WorkoutSyncAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("updatedSince 를 주면 그 뒤에 바뀐 기록만 수정 시각 오름차순으로 준다")
    void syncWorkoutsUpdatedSince() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID first = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        UUID second = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()));
        Instant since = updatedAtOf(workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId());
        replace(ownerId, second, bench);
        replace(ownerId, first, bench);

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains(second.toString(), first.toString())));
    }

    @Test
    @DisplayName("세트만 고쳐도 바뀐 기록으로 잡힌다")
    void syncDetectsSetOnlyChange() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        Instant since = updatedAtOf(workoutId);

        // when
        replace(ownerId, workoutId, bench);

        // then
        assertThat(updatedAtOf(workoutId)).isAfter(since);
    }

    @Test
    @DisplayName("updatedSince 를 주면 지운 기록도 삭제 시각과 함께 온다")
    void syncIncludesDeletedWorkout() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        Instant since = updatedAtOf(workoutId);
        remove(ownerId, workoutId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(workoutId.toString()))
                .andExpect(jsonPath("$.items[0].deletedAt").isNotEmpty());
    }

    @Test
    @DisplayName("타인의 기록은 섞이지 않는다")
    void syncExcludesOthersWorkouts() throws Exception {
        // given
        Exercise bench = saveBenchPress();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("updatedSince", "2026-01-01T00:00:00Z")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(jsonPath("$.items.length()").value(0));
    }
}
