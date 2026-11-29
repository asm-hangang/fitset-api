package com.fitset.admin.auth.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 접속기록 관련 기능")
class AdminAccessLogAcceptanceTest extends AcceptanceTestSupport {

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

    private UUID adminId;
    private UUID otherAdminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
        otherAdminId = adminAccountRepository
                .save(new AdminAccount(
                        "viewer", AdminAccountFixture.PASSWORD_ENCODER.encode(AdminAccountFixture.PASSWORD), "조회자"))
                .getId();
    }

    @Test
    @DisplayName("관리자로 거르면 그 관리자의 요청 기록만 200 으로 응답한다")
    void getAccessLogsOfAdmin() throws Exception {
        // given
        mockMvc.perform(get("/api/v1/admin/me").header(HttpHeaders.AUTHORIZATION, adminBearer(otherAdminId)));
        mockMvc.perform(get("/api/v1/admin/me").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)));

        // when & then
        mockMvc.perform(get("/api/v1/admin/access-logs")
                        .param("adminId", otherAdminId.toString())
                        .param("from", today.minusDays(1).toString())
                        .param("to", today.plusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].adminLoginId").value("viewer"))
                .andExpect(jsonPath("$.items[0].adminName").value("조회자"))
                .andExpect(jsonPath("$.items[0].method").value("GET"))
                .andExpect(jsonPath("$.items[0].uri").value("/api/v1/admin/me"))
                .andExpect(jsonPath("$.items[0].status").value(200))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("기간 밖의 기록은 빼고 200 으로 응답한다")
    void excludesLogsOutsidePeriod() throws Exception {
        // given
        mockMvc.perform(get("/api/v1/admin/me").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)));

        // when & then
        mockMvc.perform(get("/api/v1/admin/access-logs")
                        .param("from", today.plusDays(2).toString())
                        .param("to", today.plusDays(3).toString())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    @DisplayName("시작일이 끝날보다 늦으면 400 INVALID_REQUEST 를 응답한다")
    void invalidWhenFromAfterTo() throws Exception {
        mockMvc.perform(get("/api/v1/admin/access-logs")
                        .param("from", today.toString())
                        .param("to", today.minusDays(1).toString())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
