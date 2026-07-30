package com.fitset.exercise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.exercise.domain.Muscle;
import com.fitset.support.IntegrationTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleApiIntegrationTest extends IntegrationTest {

    @Nested
    class 사용자는_근육_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_근육_목록_응답() throws Exception {
            em.persist(Muscle.create("가슴", "https://cdn.fitset.app/muscles/chest.webp"));

            mockMvc.perform(get("/api/v1/muscles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.muscles").isArray())
                    .andExpect(jsonPath("$.data.muscles[0].id").exists())
                    .andExpect(jsonPath("$.data.muscles[0].name").value("가슴"))
                    .andExpect(jsonPath("$.data.muscles[0].thumbnailUrl")
                            .value("https://cdn.fitset.app/muscles/chest.webp"));
        }
    }
}
