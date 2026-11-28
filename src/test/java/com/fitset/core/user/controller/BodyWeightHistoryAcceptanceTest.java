package com.fitset.core.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("체중 기록 관련 기능")
class BodyWeightHistoryAcceptanceTest extends AcceptanceTestSupport {

    private String createBody() {
        return """
                {
                  "weight": 72.4,
                  "measuredAt": "2026-07-25T07:30:00Z"
                }""";
    }

    @Test
    @DisplayName("체중을 기록하면 201과 만들어진 식별자만 응답한다")
    void createBodyWeightHistory() throws Exception {
        mockMvc.perform(post("/api/v1/body-weight-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodyWeightHistoryId").exists())
                .andExpect(jsonPath("$.weight").doesNotExist());
    }

    @Test
    @DisplayName("기록한 체중은 목록으로 다시 읽힌다")
    void readCreatedBodyWeightHistory() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/body-weight-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody()))
                .andExpect(status().isCreated());

        // when & then
        mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].weight").value(72.4))
                .andExpect(jsonPath("$.items[0].measuredAt").value("2026-07-25T07:30:00Z"));
    }

    @Test
    @DisplayName("weight 가 없으면 400 INVALID_REQUEST 를 응답한다")
    void createBodyWeightHistoryWithoutWeight() throws Exception {
        String body = createBody().replace("\"weight\": 72.4", "\"weight\": null");

        mockMvc.perform(post("/api/v1/body-weight-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/body-weight-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("체중 기록을 조회하면 본인 기록만 측정일 최신순으로 200과 전건을 응답한다")
    void getBodyWeightHistories() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "73.10", "2026-07-20T07:30:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "72.40", "2026-07-25T07:30:00Z"));
        bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "60.00", "2026-07-26T07:30:00Z"));

        // when & then
        mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].weight").value(72.4))
                .andExpect(jsonPath("$.items[1].weight").value(73.1))
                .andExpect(jsonPath("$.hasNext").doesNotExist());
    }

    @Test
    @DisplayName("기록이 없으면 빈 배열을 응답한다")
    void getBodyWeightHistoriesWhenEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("본인 체중 기록을 삭제하면 204 를 응답한다")
    void deleteBodyWeightHistory() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        BodyWeightHistory log = bodyWeightHistoryRepository.save(
                BodyWeightHistoryFixture.bodyWeightHistory(userId, "72.40", "2026-07-25T07:30:00Z"));

        // when & then
        mockMvc.perform(delete("/api/v1/body-weight-logs/{id}", log.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                .andExpect(status().isNoContent());
    }
}
