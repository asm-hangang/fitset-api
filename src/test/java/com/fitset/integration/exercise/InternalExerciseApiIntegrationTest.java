package com.fitset.integration.exercise;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.fixture.exercise.ExercisePersister;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class InternalExerciseApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    EntityManager em;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Nested
    class AI_서버는_종목_마스터를_slug로_조회할_수_있다 {

        @Test
        void 존재하는_slug면_200과_종목_정보() throws Exception {
            ExercisePersister.persistBenchPress(em);

            mockMvc.perform(get("/internal/exercises/{slug}", "barbell-bench-press"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.slug").value("barbell-bench-press"))
                    .andExpect(jsonPath("$.data.name").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.data.primaryMuscles[0]").value("chest"))
                    .andExpect(jsonPath("$.data.secondaryMuscles[0]").value("triceps"))
                    .andExpect(jsonPath("$.data.equipment").value("barbell"))
                    .andExpect(jsonPath("$.data.difficulty").value("INTERMEDIATE"))
                    .andExpect(jsonPath("$.data.thumbnailUrl")
                            .value("https://cdn.test/thumbnails/barbell-bench-press.webp"))
                    .andExpect(jsonPath("$.data.videoUrl").value("https://cdn.test/videos/barbell-bench-press.mp4"))
                    .andExpect(jsonPath("$.data.instructions.length()").value(2))
                    .andExpect(jsonPath("$.data.instructions[0]")
                            .value("벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."));
        }

        @Test
        void 존재하지_않는_slug면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/internal/exercises/{slug}", "unknown-exercise"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("EXERCISE_NOT_FOUND"));
        }
    }

    @Nested
    class 내부_API는_앱_API와_경로_규칙이_다르다 {

        @Test
        void 인증_헤더가_없어도_조회된다() throws Exception {
            ExercisePersister.persistBenchPress(em);

            mockMvc.perform(get("/internal/exercises/{slug}", "barbell-bench-press"))
                    .andExpect(status().isOk());
        }

        @Test
        void api_v1_프리픽스로는_열리지_않는다() throws Exception {
            ExercisePersister.persistBenchPress(em);

            mockMvc.perform(get("/api/v1/internal/exercises/{slug}", "barbell-bench-press"))
                    .andExpect(status().isNotFound());
        }

        @Test
        void 앱_API는_지원하지_않는_버전을_여전히_거부한다() throws Exception {
            mockMvc.perform(get("/api/v2/exercises"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_API_VERSION"));
        }
    }
}
