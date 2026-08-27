package com.fitset.workouthistory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.exercise.domain.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workouthistory.WorkoutHistoryFixture;
import com.fitset.fixture.workouthistory.WorkoutHistoryPersister;
import com.fitset.fixture.workouttemplate.WorkoutTemplatePersister;
import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouttemplate.domain.WorkoutTemplate;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class WorkoutHistoryApiIntegrationTest extends ApiIntegrationTestSupport {

    private String commitBody(UUID exerciseId) {
        return commitBody(null, exerciseId);
    }

    private String commitBody(UUID workoutTemplateId, UUID exerciseId) {
        return """
                {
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
                  ]
                }""".formatted(workoutTemplateId == null ? "null" : "\"" + workoutTemplateId + "\"", exerciseId);
    }

    @Nested
    class 사용자는_세션을_커밋할_수_있다 {

        @Test
        void 유효한_요청이면_201과_상세_트리_응답() throws Exception {
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(header().string(HttpHeaders.LOCATION,
                            org.hamcrest.Matchers.containsString("/api/v1/workouts/")))
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.pause").value(300))
                    .andExpect(jsonPath("$.data.activeDuration").value(3600))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].weight").value(62.5))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].reps").value(10))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].rest").value(90));
        }

        @Test
        void 루틴으로_시작한_세션이면_routineId가_응답에_담긴다() throws Exception {
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutTemplate workoutTemplate = WorkoutTemplatePersister.persistChestTemplate(em, userId, bench);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(workoutTemplate.getId(), bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.routineId").value(workoutTemplate.getId().toString()));
        }

        @Test
        void 존재하지_않는_routineId면_404_ROUTINE_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID(), bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_NOT_FOUND"));
        }

        @Test
        void 타인의_routineId여도_201로_시작된다() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutTemplate workoutTemplate = WorkoutTemplatePersister.persistChestTemplate(em, UUID.randomUUID(), bench);

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(workoutTemplate.getId(), bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.routineId").value(workoutTemplate.getId().toString()));
        }

        @Test
        void 존재하지_않는_exerciseId면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void endedAt이_startedAt보다_이르면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId())
                    .replace("\"endedAt\": \"2026-07-03T10:05:00Z\"", "\"endedAt\": \"2026-07-03T08:00:00Z\"");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void activeDuration이_경과_시간을_넘으면_400_INVALID_REQUEST() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId()).replace("\"activeDuration\": 3600", "\"activeDuration\": 3901");

            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_세션_상세를_조회할_수_있다 {

        @Test
        void 본인_세션_상세는_200과_트리_응답() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(workoutHistory.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].sets.length()").value(2));
        }

        @Test
        void 타인의_세션이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_세션_목록을_조회할_수_있다 {

        @Test
        void 본인_세션만_목록에_최신순으로_반환() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);
            WorkoutHistoryPersister.persistBenchHistory(em, UUID.randomUUID(), bench);

            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.data.items[0].pause").value(300))
                    .andExpect(jsonPath("$.data.items[0].activeDuration").value(3600))
                    .andExpect(jsonPath("$.data.page.hasNext").value(false));
        }

        @Test
        void 세션이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(0))
                    .andExpect(jsonPath("$.data.page.hasNext").value(false));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_운동_기록을_월별로_볼_수_있다 {

        @Test
        void 달을_주면_그_달_기록만_반환() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            세션을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-03T09:00:00Z"));
        }

        @Test
        void 달_안에서도_커서로_이어_받는다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            세션을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-07-04T09:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z"); // 다른 달은 커서를 넘겨도 섞이지 않아야 한다

            String body = mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07").param("limit", "1")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-04T09:00:00Z"))
                    .andExpect(jsonPath("$.data.page.hasNext").value(true))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            String lastCursor = JsonPath.read(body, "$.data.page.lastCursor");

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07").param("limit", "1")
                            .param("cursor", lastCursor)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.data.page.hasNext").value(false));
        }

        @Test
        void UTC_로는_전달_말이어도_KST_기준_달로_잡힌다() throws Exception {
            // given — KST 로는 2026년 7월 1일 오전 8시에 한 운동
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            세션을_저장한다(ownerId, bench, "2026-06-30T23:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.data.items.length()").value(1));
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026-06")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 달_표기가_어긋나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("yearMonth", "2026년 7월")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 사용자는_한_달_운동_달력을_조회할_수_있다 {

        @Test
        void 운동한_날만_날짜_오름차순_집계로_반환() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            세션을_저장한다(ownerId, bench, "2026-07-05T09:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-07-03T09:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-07-03T13:00:00Z");
            세션을_저장한다(ownerId, bench, "2026-08-03T09:00:00Z"); // 다른 달은 빠져야 한다

            // when & then
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].date").value("2026-07-03"))
                    .andExpect(jsonPath("$.data.items[0].workoutCount").value(2))
                    .andExpect(jsonPath("$.data.items[0].totalActiveDuration").value(7200))
                    .andExpect(jsonPath("$.data.items[1].date").value("2026-07-05"))
                    .andExpect(jsonPath("$.data.items[1].workoutCount").value(1));
        }

        // 날짜를 끊는 기준이 SQL 로 옮겨갔으니 경계도 DB 에 물어 확인한다.
        @Test
        void UTC_로는_전달_말일이어도_KST_날짜로_묶는다() throws Exception {
            // given — KST 로는 7월 1일 오전 8시에 한 운동
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            세션을_저장한다(ownerId, bench, "2026-06-30T23:00:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].date").value("2026-07-01"));
        }

        @Test
        void 그_달에_운동이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 달을_주지_않으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/calendar").param("yearMonth", "2026-07"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    private void 세션을_저장한다(UUID ownerId, Exercise exercise, String startedAt) {
        WorkoutHistoryPersister.persistBenchHistoryAt(em, ownerId, null, exercise,
                Instant.parse(startedAt), Instant.parse(startedAt).plus(1, ChronoUnit.HOURS));
    }

    @Nested
    class 사용자는_세션_목록을_커서로_이어_받을_수_있다 {

        @Test
        void 첫_페이지는_limit_만큼_시작_최신순으로_주고_다음_커서를_함께_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            세션_셋을_저장한다(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-05T09:00:00Z"))
                    .andExpect(jsonPath("$.data.items[1].startedAt").value("2026-07-04T09:00:00Z"))
                    .andExpect(jsonPath("$.data.page.hasNext").value(true))
                    .andExpect(jsonPath("$.data.page.lastCursor").isNotEmpty());
        }

        @Test
        void 받은_커서를_넘기면_그_다음부터_이어_준다() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            세션_셋을_저장한다(ownerId);
            String lastCursor = 첫_페이지_커서(ownerId);

            // when & then
            mockMvc.perform(get("/api/v1/workouts").param("limit", "2").param("cursor", lastCursor)
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].startedAt").value("2026-07-03T09:00:00Z"))
                    .andExpect(jsonPath("$.data.page.hasNext").value(false));
        }

        @Test
        void 커서가_깨졌으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("cursor", "망가진커서")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void limit_이_허용_범위를_벗어나면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts").param("limit", "0")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        private void 세션_셋을_저장한다(UUID ownerId) {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            for (int day = 0; day < 3; day++) {
                WorkoutHistoryPersister.persistBenchHistoryAt(em, ownerId, null, bench,
                        WorkoutHistoryFixture.STARTED_AT.plus(day, ChronoUnit.DAYS),
                        WorkoutHistoryFixture.ENDED_AT.plus(day, ChronoUnit.DAYS));
            }
        }

        private String 첫_페이지_커서(UUID ownerId) throws Exception {
            String body = mockMvc.perform(get("/api/v1/workouts").param("limit", "2")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            return JsonPath.read(body, "$.data.page.lastCursor");
        }
    }

    @Nested
    class 사용자는_세션을_전체_수정할_수_있다 {

        @Test
        void 본인_세션_수정이면_200과_교체된_상세() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(workoutHistory.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].sets.length()").value(1))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].weight").value(62.5));
        }

        @Test
        void 타인의_세션_수정이면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);

            mockMvc.perform(put("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_세션을_삭제할_수_있다 {

        @Test
        void 타인의_세션_삭제면_403_WORKOUT_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_FORBIDDEN"));
        }

        @Test
        void 본인_세션_삭제면_204() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            WorkoutHistory workoutHistory = WorkoutHistoryPersister.persistBenchHistory(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", workoutHistory.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 존재하지_않는_세션이면_404_WORKOUT_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/workouts/{workoutHistoryId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("WORKOUT_NOT_FOUND"));
        }
    }
}
