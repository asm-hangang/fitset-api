package com.fitset.global.exception.handler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("전역 예외 처리")
@Tag("integration")
class GlobalExceptionHandlerIntegrationTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("경로의 식별자가 UUID 가 아니면 400 INVALID_REQUEST 를 응답한다")
    void invalidRequestWhenPathIdNotUuid() throws Exception {
        mockMvc.perform(get("/api/v1/workouts/{workoutId}", "not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("workoutId"))
                .andExpect(jsonPath("$.details[0].value").value("not-a-uuid"));
    }

    @Test
    @DisplayName("페이지가 숫자가 아니면 400 INVALID_REQUEST 를 응답한다")
    void invalidRequestWhenPageNotNumber() throws Exception {
        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("page"));
    }

    @Test
    @DisplayName("필수 파라미터가 없으면 400 INVALID_REQUEST 를 응답한다")
    void invalidRequestWhenRequiredParamMissing() throws Exception {
        mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details[0].field").value("nickname"));
    }

    @Test
    @DisplayName("본문이 JSON 이 아니면 400 INVALID_REQUEST 를 응답한다")
    void invalidRequestWhenBodyNotJson() throws Exception {
        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
