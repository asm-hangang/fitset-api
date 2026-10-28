package com.fitset.api.routine.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.routine.RoutineFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExerciseFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.routine.Routine;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class RoutineApiIntegrationTest extends ApiIntegrationTestSupport {

    private static final String WORKOUT_BODY = """
            {
              "clientId": "%s",
              "routineId": "%s",
              "startedAt": "2026-07-03T09:00:00Z",
              "endedAt": "2026-07-03T10:05:00Z",
              "activeDuration": 3600,
              "exercises": [ { "exerciseId": "%s", "sets": [ { "weight": 60.0, "reps": 10, "duration": 0, "rest": 90 } ] } ],
              "feed": { "visibility": "PUBLIC" }
            }""";

    private UUID 커밋한다(UUID userId, String body) throws Exception {
        String response = mockMvc.perform(post("/api/v1/routines")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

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
                }""".formatted(UUID.randomUUID(), exerciseId);
    }

    @Nested
    class 사용자는_루틴을_만들_수_있다 {

        @Test
        void 유효한_요청이면_201과_만들어진_식별자만_응답() throws Exception {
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
        void 만든_루틴은_상세로_다시_읽힌다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = 커밋한다(userId, commitBody(bench.getId()));

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("새 루틴"))
                    .andExpect(jsonPath("$.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.exercises[0].sortOrder").value(0))
                    .andExpect(jsonPath("$.exercises[0].sets[0].targetReps").value(10));
        }

        @Test
        void 보내지_않은_계획값은_0으로_저장한다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            String body = commitBody(bench.getId()).replace("\"defaultWeight\": 60.0", "\"defaultWeight\": null");
            UUID routineId = 커밋한다(userId, body);

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exercises[0].sets[0].defaultWeight").value(0))
                    .andExpect(jsonPath("$.exercises[0].sets[0].targetDuration").value(0));
        }

        @Test
        void 존재하지_않는_exerciseId면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void 계획값이_음수면_400_INVALID_REQUEST() throws Exception {
            // given
            Exercise bench = saveBenchPress();
            String body = commitBody(bench.getId()).replace("\"targetReps\": 10", "\"targetReps\": -1");

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void name이_비면_400_INVALID_REQUEST() throws Exception {
            String body = commitBody(UUID.randomUUID()).replace("\"새 루틴\"", "\"\"");

            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 종목_목록에_null_원소가_있으면_400_INVALID_REQUEST() throws Exception {
            String body = """
                    { "clientId": "%s", "name": "새 루틴", "exercises": [ null ] }""".formatted(UUID.randomUUID());

            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 세트_목록에_null_원소가_있으면_400_INVALID_REQUEST() throws Exception {
            // given
            Exercise bench = saveBenchPress();
            String body = """
                    { "clientId": "%s", "name": "새 루틴", "exercises": [ { "exerciseId": "%s", "sets": [ null ] } ] }"""
                    .formatted(UUID.randomUUID(), bench.getId());

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/routines")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 앱이_같은_루틴을_다시_보내도_하나만_만들어진다 {

        private String bodyWith(UUID clientId, UUID exerciseId) {
            return commitBody(exerciseId).replaceFirst("\"clientId\": \"[^\"]+\"", "\"clientId\": \"" + clientId + "\"");
        }

        private long 루틴_수(UUID userId) {
            em.flush();
            em.clear();
            return em.createQuery("select count(t) from Routine t where t.userId = :userId", Long.class)
                    .setParameter("userId", userId)
                    .getSingleResult();
        }

        @Test
        void 같은_clientId면_내용이_달라도_처음_만든_루틴_ID를_201로_돌려준다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID clientId = UUID.randomUUID();
            UUID routineId = 커밋한다(userId, bodyWith(clientId, bench.getId()));

            // when
            UUID resentRoutineId = 커밋한다(userId, bodyWith(clientId, bench.getId()).replace("새 루틴", "다른 루틴"));

            // then
            assertThat(resentRoutineId).isEqualTo(routineId);
            assertThat(루틴_수(userId)).isEqualTo(1);
            assertThat(em.find(Routine.class, routineId).getName()).isEqualTo("새 루틴");
        }

        @Test
        void 다른_사용자가_같은_clientId를_보내면_따로_만든다() throws Exception {
            // given
            UUID clientId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID otherRoutineId = 커밋한다(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

            // when
            UUID routineId = 커밋한다(UUID.randomUUID(), bodyWith(clientId, bench.getId()));

            // then
            assertThat(routineId).isNotEqualTo(otherRoutineId);
        }

        @Test
        void 지운_루틴의_clientId면_409_ROUTINE_DELETED() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID clientId = UUID.randomUUID();
            UUID routineId = 커밋한다(userId, bodyWith(clientId, bench.getId()));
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
            assertThat(루틴_수(userId)).isEqualTo(1);
        }

        @Test
        void clientId가_없으면_400_INVALID_REQUEST() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId()).replaceFirst("\"clientId\": \"[^\"]+\",", "")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 수정해도_처음_보낸_clientId로_알아본다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID clientId = UUID.randomUUID();
            UUID routineId = 커밋한다(userId, bodyWith(clientId, bench.getId()));
            mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID(), bench.getId())))
                    .andExpect(status().isNoContent());

            // when
            UUID resentRoutineId = 커밋한다(userId, bodyWith(clientId, bench.getId()));

            // then
            assertThat(resentRoutineId).isEqualTo(routineId);
        }
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 존재하는_본인_루틴이면_200과_상세_트리_응답() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(routineId.toString()))
                    .andExpect(jsonPath("$.name").value("가슴·삼두 루틴 A"))
                    .andExpect(jsonPath("$.isAiGenerated").value(false))
                    .andExpect(jsonPath("$.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.exercises[0].sortOrder").value(0))
                    .andExpect(jsonPath("$.exercises[0].sets[0].sortOrder").value(0))
                    .andExpect(jsonPath("$.exercises[0].sets[0].defaultWeight").value(60.0))
                    .andExpect(jsonPath("$.exercises[0].sets[0].targetReps").value(10))
                    .andExpect(jsonPath("$.exercises[0].sets[1].sortOrder").value(1));
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
        }

        @Test
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/routines/{routineId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_루틴_목록을_조회할_수_있다 {

        @Test
        void 본인_루틴만_200과_요약_목록으로_반환() throws Exception {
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
        void 이_루틴으로_한_가장_최근_운동_시각을_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId(), Instant.parse("2026-07-10T09:00:00Z"), Instant.parse("2026-07-10T10:05:00Z")));
            workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId(), Instant.parse("2026-07-17T09:00:00Z"), Instant.parse("2026-07-17T10:05:00Z")));
            workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId(), Instant.parse("2026-07-20T09:00:00Z"), Instant.parse("2026-07-20T10:05:00Z")));

            // when & then
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.items[0].setCount").value(2))
                    .andExpect(jsonPath("$.items[0].lastPerformedAt").value("2026-07-17T09:00:00Z"));
        }

        @Test
        void 루틴에_담은_종목을_순서대로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            Exercise squat = exerciseRepository.save(ExerciseFixture.squatEntity(bench.getEquipmentId()));
            커밋한다(ownerId, """
                    {
                      "clientId": "%s",
                      "name": "하체·가슴",
                      "exercises": [
                        { "exerciseId": "%s", "sets": [ { "targetReps": 10 } ] },
                        { "exerciseId": "%s", "sets": [ { "targetReps": 10 } ] }
                      ]
                    }""".formatted(UUID.randomUUID(), squat.getId(), bench.getId()));

            // when & then
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].exercises.length()").value(2))
                    .andExpect(jsonPath("$.items[0].exercises[0].exerciseId").value(squat.getId().toString()))
                    .andExpect(jsonPath("$.items[0].exercises[0].exerciseName").value("바벨 스쿼트"))
                    .andExpect(jsonPath("$.items[0].exercises[1].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.items[0].exercises[1].exerciseName").value("바벨 벤치프레스"));
        }

        @Test
        void 루틴이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(0))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }
    }

    @Nested
    class 사용자는_루틴_목록을_페이지로_이어_받을_수_있다 {

        @Test
        void 첫_페이지는_limit_만큼_최근_수정순으로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            루틴_셋을_저장한다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/routines").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[0].name").value("루틴 3"))
                    .andExpect(jsonPath("$.items[1].name").value("루틴 2"))
                    .andExpect(jsonPath("$.hasNext").value(true));
        }

        @Test
        void 다음_페이지_번호를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            루틴_셋을_저장한다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/routines").param("limit", "2").param("page", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].name").value("루틴 1"))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }

        @Test
        void page_가_음수면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/routines").param("page", "-1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/routines").param("limit", "101")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        private void 루틴_셋을_저장한다(UUID ownerId) {
            Exercise bench = saveBenchPress();
            routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 1"));
            routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 2"));
            routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "루틴 3"));
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 본인_루틴이면_204_이고_본문이_없다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            // when & then
            mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 교체한_루틴은_상세로_다시_읽힌다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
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
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            Exercise bench = saveBenchPress();

            mockMvc.perform(put("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 본인_루틴이면_204() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            // when & then
            mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 지운_루틴은_상세로_읽거나_다시_지울_수_없다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            지운다(ownerId, routineId);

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
        void 지운_루틴은_목록에_잡히지_않고_그_루틴으로_운동을_시작할_수_없다() throws Exception {
            // given
            UUID ownerId = userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID())).getUserId();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            지운다(ownerId, routineId);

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
        void 루틴을_지우면_그_루틴으로_한_운동_기록은_루틴_없이_한_운동이_된다() throws Exception {
            // given
            UUID ownerId = userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID())).getUserId();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            UUID workoutId = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId())).getId();

            // when
            지운다(ownerId, routineId);
            em.flush();
            em.clear();

            // then
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.routineId").value(nullValue()));
        }

        @Test
        void 지워도_루틴과_종목_세트는_남는다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();

            // when
            지운다(ownerId, routineId);

            // then
            em.flush();
            em.clear();
            Routine deleted = em.find(Routine.class, routineId);
            assertThat(deleted.getDeletedAt()).isNotNull();
            assertThat(deleted.getExercises()).hasSize(1);
            assertThat(deleted.getExercises().getFirst().getSets()).hasSize(2);
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROUTINE_NOT_FOUND"));
        }
    }

    private void 지운다(UUID ownerId, UUID routineId) throws Exception {
        mockMvc.perform(delete("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                .andExpect(status().isNoContent());
    }

    private void 고친다(UUID ownerId, UUID routineId, Exercise exercise) throws Exception {
        mockMvc.perform(put("/api/v1/routines/{routineId}", routineId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitBody(exercise.getId())))
                .andExpect(status().isNoContent());
    }

    private Instant 수정_시각(UUID routineId) {
        em.flush();
        em.clear();
        return em.find(Routine.class, routineId).getUpdatedAt();
    }

    @Nested
    class 앱은_바뀐_루틴만_이어_받을_수_있다 {

        @Test
        void updatedSince를_주면_그_뒤에_바뀐_루틴만_수정_시각_오름차순으로_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID first = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            UUID second = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            Instant since = 수정_시각(routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId());
            고친다(ownerId, second, bench);
            고친다(ownerId, first, bench);

            // when & then
            mockMvc.perform(get("/api/v1/routines").param("updatedSince", since.toString())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", contains(second.toString(), first.toString())));
        }

        @Test
        void 이름이_같고_종목만_바꿔도_바뀐_루틴으로_잡힌다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.templateEntity(ownerId, bench.getId(), "새 루틴")).getId();
            Instant since = 수정_시각(routineId);

            // when
            고친다(ownerId, routineId, bench);

            // then
            assertThat(수정_시각(routineId)).isAfter(since);
        }

        @Test
        void updatedSince를_주면_지운_루틴도_삭제_시각과_함께_온다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            Instant since = 수정_시각(routineId);
            지운다(ownerId, routineId);

            // when & then
            mockMvc.perform(get("/api/v1/routines").param("updatedSince", since.toString())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(routineId.toString()))
                    .andExpect(jsonPath("$.items[0].deletedAt").isNotEmpty());
        }

        @Test
        void 지운_운동_기록은_마지막_수행_시각에서_빠진다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = saveBenchPress();
            UUID routineId = routineRepository.save(RoutineFixture.chestTemplateEntity(ownerId, bench.getId())).getId();
            UUID workoutId = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, routineId, bench.getId())).getId();
            mockMvc.perform(delete("/api/v1/workouts/{workoutId}", workoutId)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());

            // when & then
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.items[0].lastPerformedAt").value(nullValue()));
        }
    }
}
