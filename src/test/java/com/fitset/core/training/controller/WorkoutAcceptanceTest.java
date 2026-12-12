package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 기록 관련 기능")
class WorkoutAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("운동 기록을 커밋하면 201과 저장된 상세를 응답한다")
    void commitWorkout() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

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
    @DisplayName("커밋한 종목과 세트가 상세로 돌아온다")
    void readCommittedWorkout() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heartRate").value(nullValue()))
                .andExpect(jsonPath("$.pause").value(300))
                .andExpect(jsonPath("$.activeDuration").value(3600))
                .andExpect(jsonPath("$.exercises[0].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.exercises[0].exerciseName").value("바벨 벤치프레스"))
                .andExpect(jsonPath("$.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5))
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(10))
                .andExpect(jsonPath("$.exercises[0].sets[0].rest").value(90));
    }

    @Test
    @DisplayName("루틴으로 시작한 운동 기록이면 routineId 가 남는다")
    void commitWorkoutWithRoutine() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(userId, bench.getId()))
                .getId();
        UUID workoutId = commit(userId, commitBody(routineId, bench.getId()));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(jsonPath("$.routineId").value(routineId.toString()));
    }

    @Test
    @DisplayName("타인의 routineId 여도 201 로 시작된다")
    void commitWorkoutWithOthersRoutine() throws Exception {
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(UUID.randomUUID(), bench.getId()))
                .getId();

        mockMvc.perform(post("/api/v1/workouts")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(userProfileRepository
                                        .save(UserProfileFixture.profile(UUID.randomUUID()))
                                        .getUserId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(routineId, bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void commitWorkoutWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/workouts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(UUID.randomUUID())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("clientId 가 없으면 400 INVALID_REQUEST 를 응답한다")
    void commitWorkoutWithoutClientId() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId()).replaceFirst("\"clientId\": \"[^\"]+\",", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("본인 운동 기록 상세를 조회하면 200과 트리를 응답한다")
    void getWorkout() throws Exception {
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(workoutId.toString()))
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(2));
    }

    @Test
    @DisplayName("본인 운동 기록을 전체 수정하면 204 이고 본문이 없다")
    void updateWorkout() throws Exception {
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();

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
    @DisplayName("본인 운동 기록을 삭제하면 204 를 응답한다")
    void deleteWorkout() throws Exception {
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();

        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("지운 운동 기록은 상세로 읽을 수 없다")
    void readDeletedWorkout() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        remove(ownerId, workoutId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("WORKOUT_NOT_FOUND"));
    }

    @Test
    @DisplayName("지운 운동 기록은 다시 지우거나 고칠 수 없다")
    void deleteOrUpdateDeletedWorkout() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        remove(ownerId, workoutId);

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
    @DisplayName("지운 운동 기록은 목록에 잡히지 않는다")
    void listExcludesDeletedWorkout() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        remove(ownerId, workoutId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("지워도 운동 기록과 종목·세트는 남는다")
    void deleteWorkoutKeepsRows() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();

        // when
        remove(ownerId, workoutId);

        // then
        em.flush();
        em.clear();
        Workout deleted = em.find(Workout.class, workoutId);
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(deleted.getExercises()).hasSize(1);
        assertThat(deleted.getExercises().getFirst().getSets()).hasSize(2);
    }
}
