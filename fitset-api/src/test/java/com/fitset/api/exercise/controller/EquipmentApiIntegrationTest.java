package com.fitset.api.exercise.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.exercise.EquipmentCategoryFixture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class EquipmentApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_썸네일_포함_목록() throws Exception {
            // given
            equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

            // when & then
            mockMvc.perform(get("/api/v1/equipments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2))
                    .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("바벨", "덤벨")))
                    .andExpect(jsonPath(
                            "$.items[*].thumbnailUrl", hasItem("https://cdn.test/equipments/barbell.webp")));
        }
    }

    @Nested
    class 앱은_바뀌지_않은_장비_목록을_다시_받지_않는다 {

        @Test
        void 조회하면_ETag_헤더가_붙는다() throws Exception {
            // given
            equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

            // when & then
            mockMvc.perform(get("/api/v1/equipments"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists(HttpHeaders.ETAG));
        }

        @Test
        void If_None_Match가_ETag와_같으면_304와_빈_본문() throws Exception {
            // given
            equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());
            String etag = mockMvc.perform(get("/api/v1/equipments"))
                    .andReturn().getResponse().getHeader(HttpHeaders.ETAG);

            // when & then
            mockMvc.perform(get("/api/v1/equipments").header(HttpHeaders.IF_NONE_MATCH, etag))
                    .andExpect(status().isNotModified())
                    .andExpect(content().string(""));
        }

        @Test
        void If_None_Match가_ETag와_다르면_200과_목록() throws Exception {
            // given
            equipmentCategoryRepository.saveAll(EquipmentCategoryFixture.defaultEntities());

            // when & then
            mockMvc.perform(get("/api/v1/equipments").header(HttpHeaders.IF_NONE_MATCH, "\"stale\""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());
        }
    }
}
