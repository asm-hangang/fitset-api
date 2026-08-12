package com.fitset.integration.exercise;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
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
class EquipmentApiIntegrationTest {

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
    class 사용자는_장비_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_썸네일_포함_목록() throws Exception {
            // given
            ExercisePersister.persistDefaults(em);

            // when & then
            mockMvc.perform(get("/api/v1/equipments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[*].name", containsInAnyOrder("바벨", "덤벨")))
                    .andExpect(jsonPath(
                            "$.data.items[*].thumbnailUrl", hasItem("https://cdn.test/equipments/barbell.webp")));
        }
    }
}
