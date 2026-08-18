package com.fitset.exercise.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import com.fitset.fixture.exercise.ExercisePersister;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MuscleApiIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 사용자는_근육_그룹_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_썸네일_포함_목록() throws Exception {
            // given
            ExercisePersister.persistDefaultMuscles(em);

            // when & then
            mockMvc.perform(get("/api/v1/muscles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[*].name", containsInAnyOrder("가슴", "등")))
                    .andExpect(jsonPath("$.data.items[*].thumbnailUrl",
                            hasItem("https://cdn.test/muscles/chest.webp")));
        }
    }
}
