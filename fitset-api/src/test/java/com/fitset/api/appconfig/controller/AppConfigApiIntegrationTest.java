package com.fitset.api.appconfig.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.auth.ConsentFixture;
import com.fitset.core.domain.fixture.appconfig.AppConfigFixture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AppConfigApiIntegrationTest extends ApiIntegrationTestSupport {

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
        void 저장된_값이_그대로_내려온다() throws Exception {
            appConfigRepository.save(AppConfigFixture.config("1.2.0", "1.3.0"));

            mockMvc.perform(get("/api/v1/app-config"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.androidMinVersion").value("1.2.0"))
                    .andExpect(jsonPath("$.iosMinVersion").value("1.3.0"))
                    .andExpect(jsonPath("$.androidStoreUrl").value(AppConfigFixture.ANDROID_STORE_URL))
                    .andExpect(jsonPath("$.iosStoreUrl").value(nullValue()))
                    .andExpect(jsonPath("$.updateMessage").value(AppConfigFixture.UPDATE_MESSAGE))
                    .andExpect(jsonPath("$.consentVersion").value(ConsentFixture.VERSION));
        }
    }
}
