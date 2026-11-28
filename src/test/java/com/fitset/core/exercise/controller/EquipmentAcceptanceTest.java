package com.fitset.core.exercise.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.exercise.EquipmentCategoryFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("장비 관련 기능")
class EquipmentAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("장비 목록을 조회하면 200과 썸네일 포함 목록을 응답한다")
    void getEquipments() throws Exception {
        // given
        equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/equipments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("바벨", "덤벨")))
                .andExpect(jsonPath("$.items[*].thumbnailUrl", hasItem("https://cdn.test/equipments/barbell.webp")));
    }

    @Test
    @DisplayName("조회하면 ETag 헤더가 붙는다")
    void getEquipmentsWithETag() throws Exception {
        // given
        equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/equipments"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 같으면 304와 빈 본문을 응답한다")
    void getEquipmentsWithMatchingIfNoneMatch() throws Exception {
        // given
        equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());
        String etag = mockMvc.perform(get("/api/v1/equipments"))
                .andReturn()
                .getResponse()
                .getHeader(HttpHeaders.ETAG);

        // when & then
        mockMvc.perform(get("/api/v1/equipments").header(HttpHeaders.IF_NONE_MATCH, etag))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("If-None-Match 가 ETag 와 다르면 200과 목록을 응답한다")
    void getEquipmentsWithStaleIfNoneMatch() throws Exception {
        // given
        equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

        // when & then
        mockMvc.perform(get("/api/v1/equipments").header(HttpHeaders.IF_NONE_MATCH, "\"stale\""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }
}
