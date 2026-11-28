package com.fitset.core.exercise.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("근육 그룹 관련 기능")
class MuscleAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("근육 그룹 목록을 조회하면 200과 썸네일 포함 목록을 응답한다")
    void getMuscles() throws Exception {
        // given
        muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/muscles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("가슴", "등")))
                .andExpect(jsonPath("$.items[*].thumbnailUrl",
                        hasItem("https://cdn.test/muscles/chest.webp")));
    }

    @Test
    @DisplayName("조회하면 ETag 헤더가 붙는다")
    void getMusclesWithETag() throws Exception {
        // given
        muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/muscles"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 같으면 304와 빈 본문을 응답한다")
    void getMusclesWithMatchingIfNoneMatch() throws Exception {
        // given
        muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());
        String etag = mockMvc.perform(get("/api/v1/muscles"))
                .andReturn().getResponse().getHeader(HttpHeaders.ETAG);

        // when & then
        mockMvc.perform(get("/api/v1/muscles").header(HttpHeaders.IF_NONE_MATCH, etag))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 다르면 200과 목록을 응답한다")
    void getMusclesWithStaleIfNoneMatch() throws Exception {
        // given
        muscleCategoryRepository.saveAll(MuscleCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/muscles").header(HttpHeaders.IF_NONE_MATCH, "\"stale\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }
}
