package com.fitset.api.appconfig.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.fixture.auth.AdminAccountPersister;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AppConfigApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = AdminAccountPersister.persistAdmin(em);
    }

    private String body(String androidMinVersion, String iosMinVersion) {
        return """
                {
                  "androidMinVersion": "%s",
                  "iosMinVersion": "%s",
                  "androidStoreUrl": "https://play.google.com/store/apps/details?id=com.fitset.app",
                  "iosStoreUrl": null,
                  "updateMessage": "새 기능을 쓰려면 업데이트가 필요해요."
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
    class 앱은_인증_없이_앱_설정을_받는다 {

        @Test
        void 저장한_적_없으면_최소_버전_0_0_0_과_기본_문구를_준다() throws Exception {
            mockMvc.perform(get("/api/v1/app-config"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.androidMinVersion").value("0.0.0"))
                    .andExpect(jsonPath("$.iosMinVersion").value("0.0.0"))
                    .andExpect(jsonPath("$.androidStoreUrl").value(nullValue()))
                    .andExpect(jsonPath("$.iosStoreUrl").value(nullValue()))
                    .andExpect(jsonPath("$.updateMessage").value("새 버전으로 업데이트해 주세요."))
                    .andExpect(jsonPath("$.consentVersion").value(ConsentFixture.VERSION));
        }

        @Test
        void 관리자가_바꾼_값이_그대로_내려온다() throws Exception {
            update(adminBearer(adminId), body("1.2.0", "1.3.0")).andExpect(status().isNoContent());

            mockMvc.perform(get("/api/v1/app-config"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.androidMinVersion").value("1.2.0"))
                    .andExpect(jsonPath("$.iosMinVersion").value("1.3.0"))
                    .andExpect(jsonPath("$.androidStoreUrl").value("https://play.google.com/store/apps/details?id=com.fitset.app"))
                    .andExpect(jsonPath("$.iosStoreUrl").value(nullValue()))
                    .andExpect(jsonPath("$.updateMessage").value("새 기능을 쓰려면 업데이트가 필요해요."))
                    .andExpect(jsonPath("$.consentVersion").value(ConsentFixture.VERSION));
        }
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
