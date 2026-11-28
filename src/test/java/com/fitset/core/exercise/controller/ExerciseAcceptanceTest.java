package com.fitset.core.exercise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.support.AcceptanceTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("종목 관련 기능")
class ExerciseAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("존재하는 종목이면 200과 상세를 응답한다")
    void getExercise() throws Exception {
        // given
        Exercise exercise = saveBenchPress();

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
    @DisplayName("종목 목록을 조회하면 200과 목록을 응답한다")
    void getExercises() throws Exception {
        // given
        saveBenchPress();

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
                .andExpect(
                        jsonPath("$.items[0].equipment.thumbnailUrl").value("https://cdn.test/equipments/barbell.webp"))
                .andExpect(jsonPath("$.items[0].thumbnailUrl")
                        .value("https://cdn.test/thumbnails/barbell-bench-press.webp"));
    }

    @Test
    @DisplayName("조회하면 ETag 헤더가 붙는다")
    void getExercisesWithETag() throws Exception {
        // given
        saveBenchPress();

        // when & then
        mockMvc.perform(get("/api/v1/exercises"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 같으면 304와 빈 본문을 응답한다")
    void getExercisesWithMatchingIfNoneMatch() throws Exception {
        // given
        saveBenchPress();
        String etag = mockMvc.perform(get("/api/v1/exercises"))
                .andReturn()
                .getResponse()
                .getHeader(HttpHeaders.ETAG);

        // when & then
        mockMvc.perform(get("/api/v1/exercises").header(HttpHeaders.IF_NONE_MATCH, etag))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 다르면 200과 목록을 응답한다")
    void getExercisesWithStaleIfNoneMatch() throws Exception {
        // given
        saveBenchPress();

        // when & then
        mockMvc.perform(get("/api/v1/exercises").header(HttpHeaders.IF_NONE_MATCH, "\"stale\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }
}
