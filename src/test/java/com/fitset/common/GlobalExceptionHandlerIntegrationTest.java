package com.fitset.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.ApiIntegrationTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class GlobalExceptionHandlerIntegrationTest extends ApiIntegrationTestSupport {

    @Nested
    class 타입이_맞지_않는_요청값은_400_으로_답한다 {

        @Test
        void 경로의_식별자가_UUID_가_아니면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/{workoutId}", "not-a-uuid")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.error.details[0].field").value("workoutId"))
                    .andExpect(jsonPath("$.error.details[0].value").value("not-a-uuid"));
        }

        @Test
        void 페이지가_숫자가_아니면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("page", "abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.error.details[0].field").value("page"));
        }
    }

    @Nested
    class 읽을_수_없는_요청은_400_으로_답한다 {

        @Test
        void 필수_파라미터가_없으면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/workouts/stats")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("from", "2026-07-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"))
                    .andExpect(jsonPath("$.error.details[0].field").value("to"));
        }

        @Test
        void 본문이_JSON_이_아니면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(post("/api/v1/workouts")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ not json"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }
    }
}
