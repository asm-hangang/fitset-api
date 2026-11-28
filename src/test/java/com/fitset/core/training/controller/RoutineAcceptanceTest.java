package com.fitset.core.training.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.core.training.domain.Routine;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("루틴 관련 기능")
class RoutineAcceptanceTest extends AcceptanceTestSupport {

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

    private UUID commit(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.routineId"));
    }

    private String commitBody(UUID exerciseId) {
        return """
                {
                  "clientId": "%s",
                  "name": "새 루틴",
                  "isAiGenerated": false,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "defaultWeight": 60.0, "targetReps": 10, "targetDuration": null }
                      ]
                    }
                  ]
                }"""
                .formatted(UUID.randomUUID(), exerciseId);
    }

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

    private String bodyWith(UUID clientId, UUID exerciseId) {
        return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
    }

    private long routineCount(UUID userId) {
        em.flush();
        em.clear();
        return em.createQuery("select count(t) from Routine t where t.userId = :userId", Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }

    @Test
    @DisplayName("같은 clientId 로 다시 보내면 내용이 달라도 처음 만든 루틴 ID 를 201 로 돌려준다")
    void resendWithSameClientId() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));

        // when
        UUID resentRoutineId = commit(userId, bodyWith(clientId, bench.getId()).replace("새 루틴", "다른 루틴"));

        // then
        assertThat(resentRoutineId).isEqualTo(routineId);
        assertThat(routineCount(userId)).isEqualTo(1);
        assertThat(em.find(Routine.class, routineId).getName()).isEqualTo("새 루틴");
    }

    @Test
    @DisplayName("다른 사용자가 같은 clientId 를 보내면 따로 만든다")
    void createWithSameClientIdByOtherUser() throws Exception {
        // given
        UUID clientId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID otherRoutineId = commit(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

        // when
        UUID routineId = commit(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

        // then
        assertThat(routineId).isNotEqualTo(otherRoutineId);
    }

    @Test
    @DisplayName("지운 루틴의 clientId 면 409 ROUTINE_DELETED 를 응답한다")
    void resendClientIdOfDeletedRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROUTINE_DELETED"));
        assertThat(routineCount(userId)).isEqualTo(1);
    }

    @Test
    @DisplayName("수정해도 처음 보낸 clientId 로 알아본다")
    void resendAfterUpdate() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID routineId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(UUID.randomUUID(), bench.getId())))
                .andExpect(status().isNoContent());

        // when
        UUID resentRoutineId = commit(userId, bodyWith(clientId, bench.getId()));

        // then
        assertThat(resentRoutineId).isEqualTo(routineId);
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

    private void saveThreeRoutines(UUID ownerId) {
        Exercise bench = saveBenchPress();
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 1"));
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 2"));
        routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 3"));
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

    private void remove(UUID ownerId, UUID routineId) throws Exception {
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    private void replace(UUID ownerId, UUID routineId, Exercise exercise) throws Exception {
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exercise.getId())))
                .andExpect(status().isNoContent());
    }

    private Instant updatedAtOf(UUID routineId) {
        em.flush();
        em.clear();
        return em.find(Routine.class, routineId).getUpdatedAt();
    }

    @Test
    @DisplayName("updatedSince 를 주면 그 뒤에 바뀐 루틴만 수정 시각 오름차순으로 준다")
    void syncRoutinesUpdatedSince() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID first = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        UUID second = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        Instant since = updatedAtOf(routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId());
        replace(ownerId, second, bench);
        replace(ownerId, first, bench);

        // when & then
        mockMvc.perform(get("/api/v1/routines")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains(second.toString(), first.toString())));
    }

    @Test
    @DisplayName("이름이 같고 종목만 바꿔도 바뀐 루틴으로 잡힌다")
    void syncDetectsExerciseOnlyChange() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.templateEntity(ownerId, bench.getId(), "새 루틴"))
                .getId();
        Instant since = updatedAtOf(routineId);

        // when
        replace(ownerId, routineId, bench);

        // then
        assertThat(updatedAtOf(routineId)).isAfter(since);
    }

    @Test
    @DisplayName("updatedSince 를 주면 지운 루틴도 삭제 시각과 함께 온다")
    void syncIncludesDeletedRoutine() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID routineId = routineRepository
                .save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId()))
                .getId();
        Instant since = updatedAtOf(routineId);
        remove(ownerId, routineId);

        // when & then
        mockMvc.perform(get("/api/v1/routines")
                        .param("updatedSince", since.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(routineId.toString()))
                .andExpect(jsonPath("$.items[0].deletedAt").isNotEmpty());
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

    @Test
    @DisplayName("목록 페이지 크기가 범위를 벗어나면 400 INVALID_REQUEST 를 응답한다")
    void getRoutinesWithLimitOutOfRange() throws Exception {
        mockMvc.perform(get("/api/v1/routines")
                        .param("limit", "101")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
