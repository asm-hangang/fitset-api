package com.fitset.core.training.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 기록 조회")
class WorkoutQueryAcceptanceTest extends WorkoutAcceptanceSupport {
    @Test
    @DisplayName("운동 기록 목록을 조회하면 본인 기록만 동기화 시각과 함께 응답한다")
    void getWorkouts() throws Exception {
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, bench.getId()));

        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(workoutId.toString()))
                .andExpect(jsonPath("$.items[0].routineName").value(nullValue()))
                .andExpect(jsonPath("$.items[0].updatedAt")
                        .value(updatedAtOf(workoutId).toString()))
                .andExpect(jsonPath("$.items[0].deletedAt").value(nullValue()))
                .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                .andExpect(jsonPath("$.items[0].pause").value(300))
                .andExpect(jsonPath("$.items[0].activeDuration").value(3600))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("운동 기록이 없으면 빈 배열을 응답한다")
    void getWorkoutsWhenEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("달을 주면 한국 시간 기준 해당 월의 기록만 응답한다")
    void getWorkoutsByMonth() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        saveWorkoutAt(ownerId, bench, "2026-06-30T15:00:00Z");
        saveWorkoutAt(ownerId, bench, "2026-07-31T15:00:00Z");

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-07")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-06-30T15:00:00Z"));
    }

    @Test
    @DisplayName("첫 페이지는 limit 만큼 시작 최신순으로 준다")
    void getWorkoutsFirstPage() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        saveThreeWorkouts(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts").param("limit", "2").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-05T09:00:00Z"))
                .andExpect(jsonPath("$.items[1].startedAt").value("2026-07-04T09:00:00Z"))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("다음 페이지 번호를 넘기면 그 다음부터 이어 준다")
    void getWorkoutsNextPage() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        saveThreeWorkouts(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("limit", "2")
                        .param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("소모 칼로리는 운동 시점의 체중으로 계산한다")
    void caloriesFromWeightAtWorkout() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "70.00", "2026-07-01T00:00:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "80.00", "2026-07-10T00:00:00Z"));

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.calories").value(245));
    }

    @Test
    @DisplayName("운동 이전 체중이 없으면 가장 오래된 체중으로 계산한다")
    void caloriesFromOldestWeightWhenNoneBefore() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "70.00", "2026-07-10T00:00:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "80.00", "2026-07-20T00:00:00Z"));
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(245));
    }

    @Test
    @DisplayName("체중 기록이 없으면 소모 칼로리는 null 이다")
    void caloriesNullWithoutBodyWeight() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(nullValue()));
    }

    @Test
    @DisplayName("루틴으로 거르면 그 루틴의 기록만 총 볼륨과 함께 최신순으로 준다")
    void getWorkoutsByRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(userId, bench.getId()))
                .getId();
        UUID older = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(
                        userId,
                        routineId,
                        bench.getId(),
                        Instant.parse("2026-07-10T09:00:00Z"),
                        Instant.parse("2026-07-10T10:05:00Z")))
                .getId();
        UUID newer = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(
                        userId,
                        routineId,
                        bench.getId(),
                        Instant.parse("2026-07-17T09:00:00Z"),
                        Instant.parse("2026-07-17T10:05:00Z")))
                .getId();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId()));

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
    @DisplayName("중량이 없는 기록의 총 볼륨은 0 이다")
    void totalVolumeZeroWithoutWeight() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        workoutRepository.save(WorkoutFixture.bodyweightWorkoutEntity(
                userId, bench, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT));

        // when & then
        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].totalVolume").value(0));
    }

    private void saveWorkoutAt(UUID ownerId, Exercise exercise, String startedAt) {
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                ownerId,
                null,
                exercise.getId(),
                Instant.parse(startedAt),
                Instant.parse(startedAt).plus(1, ChronoUnit.HOURS)));
    }

    private void saveThreeWorkouts(UUID ownerId) {
        Exercise bench = saveBenchPress();
        for (int day = 0; day < 3; day++) {
            workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                    ownerId,
                    null,
                    bench.getId(),
                    WorkoutFixture.STARTED_AT.plus(day, ChronoUnit.DAYS),
                    WorkoutFixture.ENDED_AT.plus(day, ChronoUnit.DAYS)));
        }
    }
}
