package com.fitset.admin.auth.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DisplayName("관리자 로그인 잠금")
@Tag("integration")
class AdminLoginLockIntegrationTest extends AcceptanceTestSupport {

    private UUID adminId;

    @BeforeEach
    void saveAdmin() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    @AfterEach
    void deleteAdmin() {
        adminAccountRepository.deleteById(adminId);
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"loginId":"%s","password":"%s"}"""
                        .formatted(AdminAccountFixture.LOGIN_ID, password)));
    }

    @Test
    @DisplayName("5번 틀린 실패가 커밋되어 맞는 비밀번호도 401 ADMIN_LOGIN_LOCKED 를 응답한다")
    void lockedAfterFiveCommittedFailures() throws Exception {
        // given
        for (int i = 0; i < 5; i++) {
            login("wrong-password")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("ADMIN_LOGIN_FAILED"));
        }

        // when & then
        login(AdminAccountFixture.PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ADMIN_LOGIN_LOCKED"));
    }
}
