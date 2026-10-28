package com.fitset.api.mlmodel.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class MlModelApiIntegrationTest extends ApiIntegrationTestSupport {

    @MockitoBean
    MlServerClient mlServerClient;

    @MockitoBean
    ModelUrlSigner modelUrlSigner;

    @Nested
    class 사용자는_최신_모델을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_서명된_URL_과_최신_여부() throws Exception {
            // given
            given(mlServerClient.getLatestModels(Platform.IOS)).willReturn(new LatestModels(
                    new LatestModels.Classifier(
                            "v1.3",
                            "ios/v1.3/FitSet.mlpackage.zip",
                            "https://cdn.test/models/class-mapping.json",
                            Instant.parse("2026-09-26T09:00:00Z")),
                    List.of(new LatestModels.PhaseModel(
                            "PUSHUP",
                            "v1.1",
                            "ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip",
                            "ios/001_PUSHUP/v1.1/meta.json",
                            Instant.parse("2026-09-27T01:00:00Z")))));
            given(modelUrlSigner.classifierUrl(anyString())).willAnswer(invocation -> "https://signed.test/" + invocation.getArgument(0));
            given(modelUrlSigner.phaseUrl(anyString())).willAnswer(invocation -> "https://signed.test/" + invocation.getArgument(0));

            // when & then
            mockMvc.perform(get("/api/v1/models/latest")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("platform", "IOS")
                            .param("classifierVersion", "v1.2")
                            .param("phaseVersions", "PUSHUP:v1.1,SQUAT:v1.0"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.classifier.latestVersion").value("v1.3"))
                    .andExpect(jsonPath("$.classifier.modelUrl").value("https://signed.test/ios/v1.3/FitSet.mlpackage.zip"))
                    .andExpect(jsonPath("$.classifier.metaUrl").value("https://cdn.test/models/class-mapping.json"))
                    .andExpect(jsonPath("$.classifier.updatedAt").value("2026-09-26T09:00:00Z"))
                    .andExpect(jsonPath("$.classifier.isUpToDate").value(false))
                    .andExpect(jsonPath("$.phaseModels[0].class").value("PUSHUP"))
                    .andExpect(jsonPath("$.phaseModels[0].metaUrl").value("https://signed.test/ios/001_PUSHUP/v1.1/meta.json"))
                    .andExpect(jsonPath("$.phaseModels[0].isUpToDate").value(true));
        }

        @Test
        void 토큰이_없으면_401() throws Exception {
            mockMvc.perform(get("/api/v1/models/latest").param("platform", "IOS"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void 플랫폼이_없거나_모르는_값이면_400_INVALID_REQUEST() throws Exception {
            mockMvc.perform(get("/api/v1/models/latest")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
            mockMvc.perform(get("/api/v1/models/latest")
                            .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID()))
                            .param("platform", "WINDOWS"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }
}
