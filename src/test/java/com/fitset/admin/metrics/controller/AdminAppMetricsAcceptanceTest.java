package com.fitset.admin.metrics.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 앱 이용 지표 관련 기능")
class AdminAppMetricsAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @Test
    @DisplayName("BigQuery 인증 정보가 없으면 500 ANALYTICS_UNAVAILABLE 을 응답한다")
    void unavailableWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/admin/metrics/app")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("ANALYTICS_UNAVAILABLE"));
    }

    @Test
    @DisplayName("기간이 180일을 넘으면 400 INVALID_REQUEST 를 응답한다")
    void badRequestWhenPeriodTooLong() throws Exception {
        mockMvc.perform(get("/api/v1/admin/metrics/app")
                        .param("days", "181")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
