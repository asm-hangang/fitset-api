package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("루틴 삭제와 운동 연동")
class RoutineDeletionAcceptanceTest extends RoutineAcceptanceSupport {
    @Test
    @DisplayName("본인 루틴을 삭제하면 204 를 응답한다")
    void deleteRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();

        // when & then
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("지운 루틴은 상세로 읽거나 다시 지울 수 없다")
    void readOrDeleteDeletedRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        remove(ownerId, routineId);

        // when & then
        mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
    }

    @Test
    @DisplayName("지운 루틴은 목록에 잡히지 않고 그 루틴으로 운동을 시작할 수 없다")
    void listOrStartWorkoutWithDeletedRoutine() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        remove(ownerId, routineId);

        // when & then
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(WORKOUT_BODY.formatted(UUID.randomUUID(), routineId, bench.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
    }

    @Test
    @DisplayName("루틴을 지우면 그 루틴으로 한 운동 기록은 루틴 없이 한 운동이 된다")
    void deleteRoutineUnlinksWorkouts() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId()))
                .getId();

        // when
        remove(ownerId, routineId);
        em.flush();
        em.clear();

        // then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routineId").value(nullValue()));
    }

    @Test
    @DisplayName("루틴을 지우면 떼어 낸 운동 기록이 updatedSince 동기화에 잡힌다")
    void deleteRoutineMarksWorkoutsUpdated() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId()))
                .getId();
        em.flush();
        em.clear();
        Instant since = em.find(Workout.class, workoutId).getUpdatedAt();

        // when
        remove(ownerId, routineId);
        em.flush();
        em.clear();

        // then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(workoutId.toString()))
                .andExpect(jsonPath("$.items[0].routineName").value(nullValue()));
    }

    @Test
    @DisplayName("지워도 루틴과 종목·세트는 남는다")
    void deleteRoutineKeepsRows() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();

        // when
        remove(ownerId, routineId);

        // then
        em.flush();
        em.clear();
        Routine deleted = em.find(Routine.class, routineId);
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(deleted.getExercises()).hasSize(1);
        assertThat(deleted.getExercises().getFirst().getSets()).hasSize(2);
    }

    @Test
    @DisplayName("지운 운동 기록은 마지막 수행 시각에서 빠진다")
    void lastPerformedExcludesDeletedWorkout() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId()))
                .getId();
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items[0].lastPerformedAt").value(nullValue()));
    }

    private static final String WORKOUT_BODY =
            """
            {
              "clientId": "%s",
              "routineId": "%s",
              "startedAt": "2026-07-03T09:00:00Z",
              "endedAt": "2026-07-03T10:05:00Z",
              "activeDuration": 3600,
              "exercises": [ { "exerciseId": "%s", "sets": [ { "weight": 60.0, "reps": 10, "duration": 0, "rest": 90 } ] } ],
              "feed": { "visibility": "PUBLIC" }
            }""";
}
