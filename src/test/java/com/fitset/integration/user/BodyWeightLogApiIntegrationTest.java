package com.fitset.integration.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.auth.token.JwtProvider;
import com.fitset.auth.web.JwtAuthenticationFilter;
import com.fitset.fixture.user.BodyWeightLogFixture;
import com.fitset.user.domain.BodyWeightLog;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class BodyWeightLogApiIntegrationTest {

    @Autowired
    WebApplicationContext context;

    @Autowired
    JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    JwtProvider jwtProvider;

    @Autowired
    EntityManager em;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(jwtAuthenticationFilter)
                .build();
    }

    private String bearer(UUID userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    private String createBody() {
        return """
                {
                  "weightKg": 72.4,
                  "measuredAt": "2026-07-25T07:30:00Z"
                }""";
    }

    @Nested
    class 사용자는_체중을_기록할_수_있다 {

        @Test
        void 유효한_요청이면_201과_기록_응답() throws Exception {
            mockMvc.perform(post("/api/v1/body-weight-logs")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBody()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.id").exists())
                    .andExpect(jsonPath("$.data.weightKg").value(72.4))
                    .andExpect(jsonPath("$.data.measuredAt").value("2026-07-25T07:30:00Z"));
        }

        @Test
        void weightKg가_없으면_400_INVALID_REQUEST() throws Exception {
            String body = createBody().replace("\"weightKg\": 72.4", "\"weightKg\": null");

            mockMvc.perform(post("/api/v1/body-weight-logs")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void weightKg가_0_이하면_400_INVALID_REQUEST() throws Exception {
            String body = createBody().replace("\"weightKg\": 72.4", "\"weightKg\": 0");

            mockMvc.perform(post("/api/v1/body-weight-logs")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST"));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(post("/api/v1/body-weight-logs")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBody()))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_전건_조회할_수_있다 {

        @Test
        void 본인_기록만_측정일_최신순으로_200과_전건_반환() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            BodyWeightLogFixture.persistLog(em, userId, "73.10", "2026-07-20T07:30:00Z");
            BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-25T07:30:00Z");
            BodyWeightLogFixture.persistLog(em, UUID.randomUUID(), "60.00", "2026-07-26T07:30:00Z");

            // when & then
            mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(2))
                    .andExpect(jsonPath("$.data.items[0].weightKg").value(72.4))
                    .andExpect(jsonPath("$.data.items[1].weightKg").value(73.1))
                    .andExpect(jsonPath("$.data.page").doesNotExist());
        }

        @Test
        void 기록이_없으면_빈_배열() throws Exception {
            mockMvc.perform(get("/api/v1/body-weight-logs")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items.length()").value(0));
        }

        @Test
        void 인증이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/body-weight-logs"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    class 사용자는_본인_체중_기록을_삭제할_수_있다 {

        @Test
        void 본인_기록이면_204() throws Exception {
            // given
            UUID userId = UUID.randomUUID();
            BodyWeightLog log = BodyWeightLogFixture.persistLog(em, userId, "72.40", "2026-07-25T07:30:00Z");

            // when & then
            mockMvc.perform(delete("/api/v1/body-weight-logs/{id}", log.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(userId)))
                    .andExpect(status().isNoContent());
        }

        @Test
        void 존재하지_않으면_404_BODY_WEIGHT_LOG_NOT_FOUND() throws Exception {
            mockMvc.perform(delete("/api/v1/body-weight-logs/{id}", UUID.randomUUID())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("BODY_WEIGHT_LOG_NOT_FOUND"));
        }

        @Test
        void 타인_기록이면_403_BODY_WEIGHT_LOG_FORBIDDEN() throws Exception {
            // given
            BodyWeightLog log = BodyWeightLogFixture.persistLog(
                    em, UUID.randomUUID(), "72.40", "2026-07-25T07:30:00Z");

            // when & then
            mockMvc.perform(delete("/api/v1/body-weight-logs/{id}", log.getId())
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("BODY_WEIGHT_LOG_FORBIDDEN"));
        }
    }
}
