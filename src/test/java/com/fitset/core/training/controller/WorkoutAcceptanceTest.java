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
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.training.RoutineFixture;
import com.fitset.fixture.training.WorkoutFixture;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("운동 기록 관련 기능")
class WorkoutAcceptanceTest extends AcceptanceTestSupport {

    private UUID commit(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private String commitBody(UUID exerciseId) {
        return commitBody(null, exerciseId);
    }

    private String commitBody(UUID routineId, UUID exerciseId) {
        return """
                {
                  "clientId": "%s",
                  "routineId": %s,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 }
                      ]
                    }
                  ],
                  "feed": { "content": "오운완", "visibility": "PRIVATE", "hideWeight": true }
                }"""
                .formatted(UUID.randomUUID(), routineId == null ? "null" : "\"" + routineId + "\"", exerciseId);
    }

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

    private String bodyWith(UUID clientId, UUID exerciseId) {
        return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
    }

    private long workoutCount(UUID userId) {
        em.flush();
        em.clear();
        return em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                .setParameter("userId", userId)
                .getSingleResult();
    }

    @Test
    @DisplayName("같은 clientId 로 다시 보내면 내용이 달라도 처음 저장한 기록을 201 로 돌려준다")
    void resendWithSameClientId() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId()).replace("62.5", "100.0")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(workoutId.toString()))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(62.5));
        assertThat(workoutCount(userId)).isEqualTo(1);
    }

    @Test
    @DisplayName("다른 사용자가 같은 clientId 를 보내면 따로 저장한다")
    void commitWithSameClientIdByOtherUser() throws Exception {
        // given
        UUID clientId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID otherWorkoutId = commit(
                userProfileRepository
                        .save(UserProfileFixture.profile(UUID.randomUUID()))
                        .getUserId(),
                bodyWith(clientId, bench.getId()));

        // when
        UUID workoutId = commit(
                userProfileRepository
                        .save(UserProfileFixture.profile(UUID.randomUUID()))
                        .getUserId(),
                bodyWith(clientId, bench.getId()));

        // then
        assertThat(workoutId).isNotEqualTo(otherWorkoutId);
    }

    @Test
    @DisplayName("지운 기록의 clientId 면 409 WORKOUT_DELETED 를 응답한다")
    void resendClientIdOfDeletedWorkout() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(clientId, bench.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORKOUT_DELETED"));
        assertThat(workoutCount(userId)).isEqualTo(1);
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
    @DisplayName("수정해도 처음 보낸 clientId 로 알아본다")
    void resendAfterUpdate() throws Exception {
        // given
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID clientId = UUID.randomUUID();
        UUID workoutId = commit(userId, bodyWith(clientId, bench.getId()));
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWith(UUID.randomUUID(), bench.getId())))
                .andExpect(status().isNoContent());

        // when
        UUID resentWorkoutId = commit(userId, bodyWith(clientId, bench.getId()));

        // then
        assertThat(resentWorkoutId).isEqualTo(workoutId);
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
    @DisplayName("운동 기록 목록을 조회하면 본인 기록만 최신순으로 응답한다")
    void getWorkouts() throws Exception {
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()));
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(UUID.randomUUID(), null, bench.getId()));

        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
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
    @DisplayName("달을 주면 그 달 기록만 응답한다")
    void getWorkoutsByMonth() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        saveWorkoutAt(ownerId, bench, "2026-07-03T09:00:00Z");
        saveWorkoutAt(ownerId, bench, "2026-08-03T09:00:00Z");

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-07")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"));
    }

    @Test
    @DisplayName("달 안에서도 다음 페이지로 이어 받는다")
    void getWorkoutsByMonthNextPage() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        saveWorkoutAt(ownerId, bench, "2026-07-03T09:00:00Z");
        saveWorkoutAt(ownerId, bench, "2026-07-04T09:00:00Z");
        saveWorkoutAt(ownerId, bench, "2026-08-03T09:00:00Z"); // 다른 달은 페이지를 넘겨도 섞이지 않아야 한다

        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-07")
                        .param("limit", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-04T09:00:00Z"))
                .andExpect(jsonPath("$.hasNext").value(true));

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-07")
                        .param("limit", "1")
                        .param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("UTC 로는 전달 말이어도 KST 기준 달로 잡힌다")
    void getWorkoutsByMonthInKst() throws Exception {
        // given — KST 로는 2026년 7월 1일 오전 8시에 한 운동
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        saveWorkoutAt(ownerId, bench, "2026-06-30T23:00:00Z");

        // when & then
        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-07")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(1));
        mockMvc.perform(get("/api/v1/workouts")
                        .param("yearMonth", "2026-06")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    private void saveWorkoutAt(UUID ownerId, Exercise exercise, String startedAt) {
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(
                ownerId,
                null,
                exercise.getId(),
                Instant.parse(startedAt),
                Instant.parse(startedAt).plus(1, ChronoUnit.HOURS)));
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
    @DisplayName("지운 운동 기록은 새 기록의 최고 기록 비교에서 빠진다")
    void personalRecordExcludesDeletedWorkout() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID heavier = commit(ownerId, commitBody(bench.getId()).replace("62.5", "100.0"));
        remove(ownerId, heavier);

        // when & then
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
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

    private String recordBody(UUID exerciseId, String sets) {
        return """
                {
                  "clientId": "%s",
                  "routineId": null,
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [ { "exerciseId": "%s", "sets": [ %s ] } ],
                  "feed": { "visibility": "PUBLIC" }
                }"""
                .formatted(UUID.randomUUID(), exerciseId, sets);
    }

    @Test
    @DisplayName("커밋 응답의 세트에 이번에 갈아치운 기록이 표시된다")
    void commitMarksPersonalRecord() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].exerciseId")
                        .value(bench.getId().toString()))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(83.33));
    }

    @Test
    @DisplayName("지난 기록을 넘지 못하면 최고 기록 표시가 붙지 않는다")
    void noPersonalRecordWhenNotExceeded() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(
                        post("/api/v1/workouts")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 80.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
    }

    @Test
    @DisplayName("같은 기록을 다시 세워도 신기록은 아니다")
    void noPersonalRecordWhenEqual() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        String sameSet = """
                { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""";
        commit(userId, recordBody(bench.getId(), sameSet));

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordBody(bench.getId(), sameSet)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false));
    }

    @Test
    @DisplayName("맨몸 종목은 중량 없이 기록해도 그대로 돌아온다")
    void commitBodyweightExerciseWithoutWeight() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        Exercise pullUp = exerciseRepository.save(ExerciseFixture.pullUpEntity(bench.getEquipmentId()));
        UUID workoutId =
                commit(userId, recordBody(pullUp.getId(), """
                        { "reps": 15, "rest": 90 }"""));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].reps").value(15))
                .andExpect(jsonPath("$.exercises[0].sets[0].weight").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].duration").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("상세에서 최고 기록인 세트에 표시가 붙는다")
    void detailMarksPersonalRecordSet() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 60.0, "reps": 10, "duration": 0, "rest": 90 },
                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(false))
                .andExpect(jsonPath("$.exercises[0].sets[1].personalRecord").value(true));
    }

    @Test
    @DisplayName("최고 기록을 쥔 운동을 지우면 같은 기록이 다시 신기록이 된다")
    void personalRecordAfterDeletingRecordHolder() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("동점인 운동의 세트를 다시 저장해도 최초 기록을 유지한다")
    void keepsFirstRecordAfterEditing() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        UUID exerciseId = saveBenchPress().getId();
        UUID first = commit(userId, commitBody(exerciseId));
        commit(userId, commitBody(exerciseId));
        mockMvc.perform(put("/api/v1/workouts/{id}", first)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exerciseId)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/workouts/{id}", first).header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true));
    }

    @Test
    @DisplayName("기록을 낮춰 수정하면 최고 기록도 따라 내려간다")
    void personalRecordFollowsLoweredUpdate() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(
                userId,
                recordBody(
                        bench.getId(),
                        """
                        { "weight": 120.0, "reps": 5, "duration": 0, "rest": 90 }"""));

        mockMvc.perform(
                        put("/api/v1/workouts/{workoutId}", workoutId)
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 90.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        post("/api/v1/workouts")
                                .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        recordBody(
                                                bench.getId(),
                                                """
                                        { "weight": 100.0, "reps": 5, "duration": 0, "rest": 90 }""")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises[0].sets[0].personalRecord").value(true))
                .andExpect(jsonPath("$.exercises[0].sets[0].oneRepMax").value(116.67));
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

    @Test
    @DisplayName("루틴 없이 한 기록은 루틴 이름이 null 이다")
    void routineNameNullWithoutRoutine() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        workoutRepository.save(WorkoutFixture.benchWorkoutEntity(userId, null, bench.getId()));

        // when & then
        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].routineName").value(nullValue()));
    }

    private List<Feed> feeds() {
        em.flush();
        em.clear();
        return em.createQuery("select f from Feed f", Feed.class).getResultList();
    }

    @Test
    @DisplayName("기록을 저장하면 요청한 한마디·공개 범위·무게 숨기기로 피드가 만들어진다")
    void commitCreatesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();

        // when
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        // then
        assertThat(feeds()).singleElement().satisfies(feed -> {
            assertThat(feed.getUserId()).isEqualTo(userId);
            assertThat(feed.getWorkoutId()).isEqualTo(workoutId);
            assertThat(feed.getContent()).isEqualTo("오운완");
            assertThat(feed.getSharing().getVisibility()).isEqualTo(FeedVisibility.PRIVATE);
            assertThat(feed.getSharing().isHideWeight()).isTrue();
        });
    }

    @Test
    @DisplayName("같은 기록을 다시 보내도 피드는 하나다")
    void resendKeepsSingleFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        String body = commitBody(bench.getId());
        UUID workoutId = commit(userId, body);

        // when
        commit(userId, body);

        // then
        assertThat(feeds()).singleElement().satisfies(feed -> assertThat(feed.getWorkoutId())
                .isEqualTo(workoutId));
    }

    @Test
    @DisplayName("프로필이 없으면 404 PROFILE_NOT_FOUND 를 응답하고 기록도 남지 않는다")
    void commitWorkoutWithoutProfile() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        Exercise bench = saveBenchPress();

        // when
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(bench.getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));

        // then
        assertThat(em.createQuery("select count(w) from Workout w where w.userId = :userId", Long.class)
                        .setParameter("userId", userId)
                        .getSingleResult())
                .isZero();
    }

    @Test
    @DisplayName("기록을 지우면 피드도 반응과 함께 지운다")
    void deleteWorkoutRemovesFeed() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(userId));
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));
        UUID feedId = feeds().getFirst().getId();
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, otherId, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedLikeRepository.save(new FeedLike(feedId, otherId));
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), userId));

        // when
        remove(userId, workoutId);

        // then
        assertThat(feeds()).isEmpty();
        assertThat(em.createQuery("select count(c) from FeedComment c where c.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
        assertThat(em.createQuery("select count(l) from FeedLike l where l.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
        assertThat(em.createQuery("select count(l) from FeedCommentLike l where l.feedId = :feedId", Long.class)
                        .setParameter("feedId", feedId)
                        .getSingleResult())
                .isZero();
    }

    private void remove(UUID ownerId, UUID workoutId) throws Exception {
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    private Instant updatedAtOf(UUID workoutId) {
        em.flush();
        em.clear();
        return em.find(Workout.class, workoutId).getUpdatedAt();
    }

    @Test
    @DisplayName("목록 항목에 수정 시각이 온다")
    void listIncludesUpdatedAt() throws Exception {
        // given
        UUID ownerId = UUID.randomUUID();
        Exercise bench = saveBenchPress();
        UUID workoutId = workoutRepository
                .save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId()))
                .getId();

        // when & then
        mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(jsonPath("$.items[0].updatedAt")
                        .value(updatedAtOf(workoutId).toString()))
                .andExpect(jsonPath("$.items[0].deletedAt").value(nullValue()));
    }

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

    private void replace(UUID ownerId, UUID workoutId, Exercise exercise) throws Exception {
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exercise.getId())))
                .andExpect(status().isNoContent());
    }

    private String bars(int count) {
        return String.join(", ", Collections.nCopies(count, "{ \"min\": 120, \"max\": 150 }"));
    }

    private String heartRateBody(UUID exerciseId, String bars, String zoneSeconds, String hideHeartRate) {
        return """
                {
                  "clientId": "%s",
                  "startedAt": "2026-07-03T09:00:00Z",
                  "endedAt": "2026-07-03T10:05:00Z",
                  "activeDuration": 3600,
                  "exercises": [
                    { "exerciseId": "%s", "sets": [ { "weight": 62.5, "reps": 10, "duration": 45, "rest": 90 } ] }
                  ],
                  "heartRate": {
                    "averageBpm": 135,
                    "maxBpm": 190,
                    "bars": [%s],
                    "zoneSeconds": [%s]
                  },
                  "feed": { "content": null, "visibility": "PUBLIC", "hideWeight": false, "hideHeartRate": %s }
                }"""
                .formatted(UUID.randomUUID(), exerciseId, bars, zoneSeconds, hideHeartRate);
    }

    @Test
    @DisplayName("심박 요약을 보내면 상세에 그대로 돌아온다")
    void commitWithHeartRate() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(heartRateBody(bench.getId(), bars(39) + ", null", "0, 600, 1800, 900, 300", "false")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.heartRate.averageBpm").value(135))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(190))
                .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                .andExpect(jsonPath("$.heartRate.bars[0].min").value(120))
                .andExpect(jsonPath("$.heartRate.bars[0].max").value(150))
                .andExpect(jsonPath("$.heartRate.bars[39]").value(nullValue()))
                .andExpect(jsonPath("$.heartRate.zoneSeconds[2]").value(1800))
                .andExpect(jsonPath("$.feed.hideHeartRate").value(false));
    }

    @Test
    @DisplayName("워치 없이 한 운동이면 heartRate 가 null 이다")
    void heartRateNullWithoutWatch() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = commit(userId, commitBody(bench.getId()));

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heartRate").value(nullValue()));
    }

    @Test
    @DisplayName("심박 숨기기를 비우면 기본으로 숨긴다")
    void hideHeartRateDefaultsToTrue() throws Exception {
        UUID userId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        String body = heartRateBody(bench.getId(), bars(40), "0, 600, 1800, 900, 300", "false")
                .replace(", \"hideHeartRate\": false", "");

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.heartRate.averageBpm").value(135));
    }

    @Test
    @DisplayName("심박을 숨긴 글은 작성자가 아니면 heartRate 가 null 이다")
    void heartRateHiddenFromOthers() throws Exception {
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, true);

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(true))
                .andExpect(jsonPath("$.heartRate").value(nullValue()));
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(WorkoutFixture.MAX_BPM));
    }

    @Test
    @DisplayName("숨기지 않은 글은 다른 사용자에게 최대 심박 없이 보인다")
    void heartRateShownWithoutMaxToOthers() throws Exception {
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, false);

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feed.hideHeartRate").value(false))
                .andExpect(jsonPath("$.heartRate.averageBpm").value(WorkoutFixture.AVERAGE_BPM))
                .andExpect(jsonPath("$.heartRate.maxBpm").value(nullValue()))
                .andExpect(jsonPath("$.heartRate.bars.length()").value(40))
                .andExpect(jsonPath("$.heartRate.zoneSeconds.length()").value(5));
    }

    @Test
    @DisplayName("기록을 지우면 심박 요약은 바로 지워진다")
    void deleteWorkoutRemovesHeartRate() throws Exception {
        // given
        UUID ownerId = userProfileRepository
                .save(UserProfileFixture.profile(UUID.randomUUID()))
                .getUserId();
        Exercise bench = saveBenchPress();
        UUID workoutId = saveBenchWorkoutWithHeartRate(ownerId, bench, true);

        // when
        remove(ownerId, workoutId);

        // then
        em.flush();
        em.clear();
        assertThat(em.find(Workout.class, workoutId).getDeletedAt()).isNotNull();
        assertThat(em.createQuery("select count(h) from WorkoutHeartRate h where h.workout.id = :workoutId", Long.class)
                        .setParameter("workoutId", workoutId)
                        .getSingleResult())
                .isZero();
    }
}
