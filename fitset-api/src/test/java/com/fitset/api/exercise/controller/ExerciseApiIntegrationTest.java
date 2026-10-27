package com.fitset.api.exercise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class ExerciseApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_종목_상세를_조회할_수_있다 {

        @Test
        void 존재하는_종목이면_200과_상세_응답() throws Exception {
            // given
            Exercise exercise = ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(get("/api/v1/exercises/{exerciseId}", exercise.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(exercise.getId().toString()))
                    .andExpect(jsonPath("$.name").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.difficulty").value("INTERMEDIATE"))
                    .andExpect(jsonPath("$.exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.primaryMuscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.secondaryMuscles[0].name").value("삼두"))
                    .andExpect(jsonPath("$.equipment.name").value("바벨"))
                    .andExpect(jsonPath("$.equipment.thumbnailUrl").value("https://cdn.test/equipments/barbell.webp"))
                    .andExpect(jsonPath("$.instructions[0].stepOrder").value(1))
                    .andExpect(jsonPath("$.instructions[1].content").value("바를 가슴 중앙까지 내렸다가 밀어 올린다."))
                    .andExpect(jsonPath("$.thumbnailUrl").value("https://cdn.test/thumbnails/barbell-bench-press.webp"))
                    .andExpect(jsonPath("$.videoUrl").value("https://cdn.test/videos/barbell-bench-press.mp4"));
        }

        @Test
        void 존재하지_않는_종목이면_404_EXERCISE_NOT_FOUND() throws Exception {
            mockMvc.perform(get("/api/v1/exercises/{exerciseId}", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("EXERCISE_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_목록_응답() throws Exception {
            // given
            ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(get("/api/v1/exercises"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].name").value("바벨 벤치프레스"))
                    .andExpect(jsonPath("$.items[0].difficulty").value("INTERMEDIATE"))
                    .andExpect(jsonPath("$.items[0].exerciseType").value("WEIGHT_AND_REPS"))
                    .andExpect(jsonPath("$.items[0].primaryMuscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.items[0].secondaryMuscles[0].name").value("삼두"))
                    .andExpect(jsonPath("$.items[0].equipment.name").value("바벨"))
                    .andExpect(jsonPath("$.items[0].equipment.thumbnailUrl")
                            .value("https://cdn.test/equipments/barbell.webp"))
                    .andExpect(jsonPath("$.items[0].thumbnailUrl")
                            .value("https://cdn.test/thumbnails/barbell-bench-press.webp"));
        }
    }

    @Nested
    class 앱은_바뀌지_않은_종목_목록을_다시_받지_않는다 {

        @Test
        void 조회하면_ETag_헤더가_붙는다() throws Exception {
            // given
            ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(get("/api/v1/exercises"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists(HttpHeaders.ETAG));
        }

        @Test
        void If_None_Match가_ETag와_같으면_304와_빈_본문() throws Exception {
            // given
            ExercisePersister.persistBenchPress(em);
            String etag = mockMvc.perform(get("/api/v1/exercises"))
                    .andReturn().getResponse().getHeader(HttpHeaders.ETAG);

            // when & then
            mockMvc.perform(get("/api/v1/exercises").header(HttpHeaders.IF_NONE_MATCH, etag))
                    .andExpect(status().isNotModified())
                    .andExpect(content().string(""));
        }

        @Test
        void If_None_Match가_ETag와_다르면_200과_목록() throws Exception {
            // given
            ExercisePersister.persistBenchPress(em);

            // when & then
            mockMvc.perform(get("/api/v1/exercises").header(HttpHeaders.IF_NONE_MATCH, "\"stale\""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());
        }
    }
}
