package com.fitset.exercise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.exercise.domain.Equipment;
import com.fitset.support.IntegrationTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EquipmentApiIntegrationTest extends IntegrationTest {

    @Nested
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_장비_목록_응답() throws Exception {
            em.persist(Equipment.create("바벨", "https://cdn.fitset.app/equipments/barbell.webp"));

            mockMvc.perform(get("/api/v1/equipments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.equipments").isArray())
                    .andExpect(jsonPath("$.data.equipments[0].id").exists())
                    .andExpect(jsonPath("$.data.equipments[0].name").value("바벨"))
                    .andExpect(jsonPath("$.data.equipments[0].thumbnailUrl")
                            .value("https://cdn.fitset.app/equipments/barbell.webp"));
        }
    }
}
