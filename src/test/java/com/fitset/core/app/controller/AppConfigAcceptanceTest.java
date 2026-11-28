package com.fitset.core.app.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.app.AppConfigFixture;
import com.fitset.fixture.auth.ConsentFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("앱 설정 관련 기능")
class AppConfigAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("저장한 적 없으면 인증 없이 최소 버전 0.0.0 과 기본 문구를 준다")
    void getAppConfigWhenNotSaved() throws Exception {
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
    @DisplayName("저장된 값이 그대로 내려온다")
    void getAppConfig() throws Exception {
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
