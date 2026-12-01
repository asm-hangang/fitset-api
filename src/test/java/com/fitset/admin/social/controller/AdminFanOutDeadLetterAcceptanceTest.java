package com.fitset.admin.social.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 fan-out DLQ 관련 기능")
class AdminFanOutDeadLetterAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @Test
    @DisplayName("DLQ 주소를 설정하지 않은 환경에서는 0건과 빈 목록을 응답한다")
    void emptyWithoutDeadLetterQueue() throws Exception {
        mockMvc.perform(get("/api/v1/admin/fan-out-dead-letters")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    @DisplayName("DLQ 주소를 설정하지 않은 환경에서 재처리하면 204 를 응답한다")
    void redriveWithoutDeadLetterQueue() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fan-out-dead-letter-redrives")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("앱 사용자 토큰으로는 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithUserToken() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fan-out-dead-letter-redrives")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }
}
