package com.fitset.integration.routine;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.AccessTokenProvider;
import com.fitset.auth.JwtAuthenticationFilter;
import com.fitset.exercise.Exercise;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.routine.RoutinePersister;
import com.fitset.routine.Routine;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class RoutineApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    AccessTokenProvider jwtProvider;

    @Autowired
    EntityManager em;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .build();
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    @Nested
    class 사용자는_본인_루틴_상세를_조회할_수_있다 {

        @Test
        void 존재하는_본인_루틴이면_200과_상세_트리_응답() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.id").value(routine.getId().toString()))
                    .andExpect(jsonPath("$.data.name").value("가슴·삼두 루틴 A"))
                    .andExpect(jsonPath("$.data.isAiGenerated").value(false))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseName").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.exercises[0].orderIndex").value(0))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].orderIndex").value(0))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].defaultWeight").value(60.0))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].targetReps").value(10))
                    .andExpect(jsonPath("$.data.exercises[0].sets[1].orderIndex").value(1));
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_NOT_FOUND"));
        }

        @Test
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            // when & then
            mockMvc.perform(get("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/routines/{routineId}", UUID.randomUUID()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_루틴_목록을_조회할_수_있다 {

        @Test
        void 본인_루틴만_200과_요약_목록으로_반환() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            RoutinePersister.persistChestRoutine(em, ownerId, bench);
            RoutinePersister.persistChestRoutine(em, UUID.randomUUID(), bench); // 타인 루틴은 제외되어야 한다

            // when & then
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(1))
                    .andExpect(jsonPath("$.data.items[0].name").value("가슴·삼두 루틴 A"))
                    .andExpect(jsonPath("$.data.items[0].isAiGenerated").value(false))
                    .andExpect(jsonPath("$.data.items[0].exerciseCount").value(1))
                    .andExpect(jsonPath("$.data.items[0].updatedAt").exists());
        }

        @Test
        void 루틴이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/routines").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }
    }

    private String commitBody(UUID exerciseId) {
        return """
                {
                  "name": "새 루틴",
                  "isAiGenerated": false,
                  "exercises": [
                    {
                      "exerciseId": "%s",
                      "sets": [
                        { "defaultWeight": 60.0, "targetReps": 10, "targetDurationSeconds": null }
                      ]
                    }
                  ]
                }""".formatted(exerciseId);
    }

    @Nested
    class 사용자는_루틴을_커밋할_수_있다 {

        @Test
        void 유효한_요청이면_201과_상세_트리_응답() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isCreated())
                    .andExpect(header().string(HttpHeaders.LOCATION,
                            org.hamcrest.Matchers.containsString("/api/v1/routines/")))
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.name").value("새 루틴"))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseId").value(bench.getId().toString()))
                    .andExpect(jsonPath("$.data.exercises[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.data.exercises[0].orderIndex").value(0))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].targetReps").value(10));
        }

        @Test
        void 존재하지_않는_exerciseId면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }

        @Test
        void 보내지_않은_측정값은_0으로_저장한다() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId()).replace("\"defaultWeight\": 60.0", "\"defaultWeight\": null");

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].defaultWeight").value(0))
                    .andExpect(jsonPath("$.data.exercises[0].sets[0].targetDurationSeconds").value(0));
        }

        @Test
        void 측정값이_음수면_400_INVALID_REQUEST() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            String body = commitBody(bench.getId()).replace("\"targetReps\": 10", "\"targetReps\": -1");

            // when & then
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void name이_비면_400_INVALID_REQUEST() throws Exception {
            String body = commitBody(UUID.randomUUID()).replace("\"새 루틴\"", "\"\"");
            mockMvc.perform(post("/api/v1/routines")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/routines")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_루틴을_전체_수정할_수_있다 {

        @Test
        void 본인_루틴이면_200과_교체된_상세_응답() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            // when & then
            mockMvc.perform(put("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(routine.getId().toString()))
                    .andExpect(jsonPath("$.data.name").value("새 루틴"))
                    .andExpect(jsonPath("$.data.exercises.length()").value(1))
                    .andExpect(jsonPath("$.data.exercises[0].sets.length()").value(1));
        }

        @Test
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            mockMvc.perform(put("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            Exercise bench = ExercisePersister.persistBenchPress(em);
            mockMvc.perform(put("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(commitBody(bench.getId())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 본인_루틴이면_204() throws Exception {
            // given
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            // when & then
            mockMvc.perform(delete("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 타인의_루틴이면_403_ROUTINE_FORBIDDEN() throws Exception {
            UUID ownerId = UUID.randomUUID();
            Exercise bench = ExercisePersister.persistBenchPress(em);
            Routine routine = RoutinePersister.persistChestRoutine(em, ownerId, bench);

            mockMvc.perform(delete("/api/v1/routines/{routineId}", routine.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_FORBIDDEN"));
        }

        @Test
        void 존재하지_않는_루틴이면_404_ROUTINE_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/routines/{routineId}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("ROUTINE_NOT_FOUND"));
        }
    }
}
