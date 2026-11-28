package com.fitset.admin.app.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.fixture.auth.AdminAccountFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("관리자 앱 설정 관련 기능")
class AdminAppConfigAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
    }

    private String body(String androidMinVersion, String iosMinVersion) {
        return """
                {
                  "androidMinVersion": "%s",
                  "iosMinVersion": "%s",
                  "androidStoreUrl": "https://play.google.com/store/apps/details?id=com.fitset.app",
                  "iosStoreUrl": null,
                  "updateMessage": "새 기능을 쓰려면 업데이트가 필요해요.",
                  "consentVersion": "2026-10-23"
                }""".formatted(androidMinVersion, iosMinVersion);
    }

    private ResultActions update(String bearer, String body) throws Exception {
        return mockMvc.perform(put("/api/v1/admin/app-config")
                .header(HttpHeaders.AUTHORIZATION, bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long configRowCount() {
        em.flush();
        em.clear();
        return em.createQuery("select count(c) from AppConfig c", Long.class).getSingleResult();
    }

    @Test
    @DisplayName("앱 설정을 처음 바꾸면 행이 생기고 다시 바꾸면 같은 행을 고친다")
    void updateAppConfigTwice() throws Exception {
        update(adminBearer(adminId), body("1.0.0", "1.0.0")).andExpect(status().isNoContent());
        update(adminBearer(adminId), body("1.1.0", "1.0.0")).andExpect(status().isNoContent());

        assertThat(configRowCount()).isEqualTo(1);
        mockMvc.perform(get("/api/v1/admin/app-config")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.androidMinVersion").value("1.1.0"));
    }

    @Test
    @DisplayName("안내 문구가 비면 400 INVALID_REQUEST 를 응답한다")
    void updateAppConfigWithBlankMessage() throws Exception {
        update(adminBearer(adminId), body("1.2.0", "1.2.0").replace("새 기능을 쓰려면 업데이트가 필요해요.", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("앱 사용자 토큰으로는 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithUserToken() throws Exception {
        update(bearer(UUID.randomUUID()), body("1.2.0", "1.2.0"))
                .andExpect(status().isUnauthorized());
    }
}
