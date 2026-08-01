package com.fitset.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class OpenApiDocsIntegrationTest {

    @Autowired
    WebApplicationContext context;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Nested
    class 개발자는_API_문서를_조회할_수_있다 {

        @Test
        void api_docs는_정식_버전_프리픽스로_경로를_노출한다() throws Exception {
            mockMvc.perform(get("/v3/api-docs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.info.title").value("FitSet API"))
                    .andExpect(jsonPath("$.paths['/api/v1/exercises']").exists())
                    .andExpect(jsonPath("$.paths['/api/1/exercises']").doesNotExist())
                    .andExpect(jsonPath("$.paths['/api/v1/exercises'].get.summary").value("운동 종목 목록 조회"))
                    .andExpect(jsonPath("$.paths['/api/v1/exercises/{exerciseId}'].get.responses.404").exists())
                    .andExpect(jsonPath("$.tags[*].name", org.hamcrest.Matchers.hasItem("운동 종목")));
        }

        @Test
        void swagger_ui_페이지에_접근할_수_있다() throws Exception {
            mockMvc.perform(get("/swagger-ui/index.html"))
                    .andExpect(status().isOk());
        }
    }
}
