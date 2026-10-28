package com.fitset.admin.appconfig.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AdminAppConfigApiIntegrationTest extends ApiIntegrationTestSupport {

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

    @Nested
    class 관리자는_앱_설정을_배포_없이_바꾼다 {

        @Test
        void 처음_바꾸면_행이_생기고_다시_바꾸면_같은_행을_고친다() throws Exception {
            update(adminBearer(adminId), body("1.0.0", "1.0.0")).andExpect(status().isNoContent());
            update(adminBearer(adminId), body("1.1.0", "1.0.0")).andExpect(status().isNoContent());

            assertThat(configRowCount()).isEqualTo(1);
            mockMvc.perform(get("/api/v1/admin/app-config")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.androidMinVersion").value("1.1.0"));
        }

        @Test
        void 버전_표기가_major_minor_patch_가_아니면_400_INVALID_REQUEST() throws Exception {
            update(adminBearer(adminId), body("1.2", "1.2.0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 안내_문구가_비면_400_INVALID_REQUEST() throws Exception {
            update(adminBearer(adminId), body("1.2.0", "1.2.0").replace("새 기능을 쓰려면 업데이트가 필요해요.", " "))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        @Test
        void 앱_사용자_토큰으로는_401_UNAUTHORIZED() throws Exception {
            update(bearer(UUID.randomUUID()), body("1.2.0", "1.2.0"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void 토큰이_없으면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(put("/api/v1/admin/app-config")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body("1.2.0", "1.2.0")))
                    .andExpect(status().isUnauthorized());
        }
    }
}
