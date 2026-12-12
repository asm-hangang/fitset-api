package com.fitset.core.training.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("루틴 관련 기능")
class RoutineAcceptanceTest extends RoutineAcceptanceSupport {
    @Test
    @DisplayName("루틴을 생성하면 201과 만들어진 식별자만 응답한다")
    void createRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();

        // when & then
        mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.routineId").exists())
                .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    @DisplayName("만든 루틴은 상세로 다시 읽힌다")
    void readCreatedRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = commit(userId, commitBody(bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 루틴"))
                .andExpect(jsonPath("$.exercises[0].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                .andExpect(jsonPath("$.exercises[0].sortOrder").value(0))
                .andExpect(jsonPath("$.exercises[0].sets[0].targetReps").value(10));
    }

    @Test
    @DisplayName("보내지 않은 계획값은 0 으로 저장한다")
    void createRoutineWithoutPlanValues() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        String body = commitBody(bench.getId()).replace("\"defaultWeight\": 60.0", "\"defaultWeight\": null");
        UUID routineId = commit(userId, body);

        // when & then
        mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].defaultWeight").value(0))
                .andExpect(jsonPath("$.exercises[0].sets[0].targetDuration").value(0));
    }

    @Test
    @DisplayName("name 이 비면 400 INVALID_REQUEST 를 응답한다")
    void createRoutineWithBlankName() throws Exception {
        String body = commitBody(UUID.randomUUID()).replace("\"새 루틴\"", "\"\"");

        mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void createRoutineWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/routines")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(UUID.randomUUID())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("본인 루틴 상세를 조회하면 200과 상세 트리를 응답한다")
    void getRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();

        // when & then
        mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(routineId.toString()))
                .andExpect(jsonPath("$.name").value("가슴·삼두 루틴 A"))
                .andExpect(jsonPath("$.isAiGenerated").value(false))
                .andExpect(jsonPath("$.exercises[0].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.exercises[0].exerciseName").value("바벨 벤치프레스"))
                .andExpect(jsonPath("$.exercises[0].sortOrder").value(0))
                .andExpect(jsonPath("$.exercises[0].sets[0].sortOrder").value(0))
                .andExpect(jsonPath("$.exercises[0].sets[0].defaultWeight").value(60.0))
                .andExpect(jsonPath("$.exercises[0].sets[0].targetReps").value(10))
                .andExpect(jsonPath("$.exercises[0].sets[1].sortOrder").value(1));
    }

    @Test
    @DisplayName("루틴 목록을 조회하면 본인 루틴만 200과 요약 목록으로 응답한다")
    void getRoutines() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()));
        routineRepository.save(RoutineFixture.chestTemplateEntity(UUID.randomUUID(), bench.getId())); // 타인 루틴은 제외되어야 한다

        // when & then
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("가슴·삼두 루틴 A"))
                .andExpect(jsonPath("$.items[0].isAiGenerated").value(false))
                .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                .andExpect(jsonPath("$.items[0].setCount").value(2))
                .andExpect(jsonPath("$.items[0].lastPerformedAt").value(nullValue()))
                .andExpect(jsonPath("$.items[0].updatedAt").exists())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("루틴 목록은 이 루틴으로 한 가장 최근 운동 시각을 준다")
    void getRoutinesWithLastPerformedAt() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                ownerId,
                routineId,
                bench.getId(),
                Instant.parse("2026-07-10T09:00:00Z"),
                Instant.parse("2026-07-10T10:05:00Z")));
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                ownerId,
                routineId,
                bench.getId(),
                Instant.parse("2026-07-17T09:00:00Z"),
                Instant.parse("2026-07-17T10:05:00Z")));
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                ownerId,
                null,
                bench.getId(),
                Instant.parse("2026-07-20T09:00:00Z"),
                Instant.parse("2026-07-20T10:05:00Z")));

        // when & then
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                .andExpect(jsonPath("$.items[0].setCount").value(2))
                .andExpect(jsonPath("$.items[0].lastPerformedAt").value("2026-07-17T09:00:00Z"));
    }

    @Test
    @DisplayName("루틴 목록은 담은 종목을 순서대로 준다")
    void getRoutinesWithExercisesInOrder() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        Exercise squat = exerciseRepository.save(ExerciseFixture.squatEntity(bench.getEquipmentId()));
        commit(
                ownerId,
                """
                {
                  "clientId": "%s",
                  "name": "하체·가슴",
                  "exercises": [
                    { "exerciseId": "%s", "sets": [ { "targetReps": 10 } ] },
                    { "exerciseId": "%s", "sets": [ { "targetReps": 10 } ] }
                  ]
                }"""
                        .formatted(UUID.randomUUID(), squat.getId(), bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].exercises.length()").value(2))
                .andExpect(jsonPath("$.items[0].exercises[0].exerciseId")
                        .value(squat.getId().toString()))
                .andExpect(jsonPath("$.items[0].exercises[0].exerciseName").value("바벨 스쿼트"))
                .andExpect(jsonPath("$.items[0].exercises[1].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.items[0].exercises[1].exerciseName").value("바벨 벤치프레스"));
    }

    @Test
    @DisplayName("루틴이 없으면 빈 배열을 응답한다")
    void getRoutinesWhenEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("첫 페이지는 limit 만큼 최근 수정순으로 준다")
    void getRoutinesFirstPage() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        saveThreeRoutines(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/routines").param("limit", "2").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].name").value("루틴 3"))
                .andExpect(jsonPath("$.items[1].name").value("루틴 2"))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("다음 페이지 번호를 넘기면 그 다음부터 이어 준다")
    void getRoutinesNextPage() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        saveThreeRoutines(ownerId);

        // when & then
        mockMvc.perform(get("/api/v1/routines")
                        .param("limit", "2")
                        .param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("루틴 1"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("본인 루틴을 전체 수정하면 204 이고 본문이 없다")
    void updateRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();

        // when & then
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("교체한 루틴은 상세로 다시 읽힌다")
    void readUpdatedRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 루틴"))
                .andExpect(jsonPath("$.exercises.length()").value(1))
                .andExpect(jsonPath("$.exercises[0].sets.length()").value(1));
    }

    @Test
    @DisplayName("목록 페이지 크기가 범위를 벗어나면 400 INVALID_REQUEST 를 응답한다")
    void getRoutinesWithLimitOutOfRange() throws Exception {
        mockMvc.perform(get("/api/v1/routines")
                        .param("limit", "101")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    private void saveThreeRoutines(UUID ownerId) {
        Exercise bench = saveBenchPress();
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 1"));
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 2"));
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 3"));
    }
}
