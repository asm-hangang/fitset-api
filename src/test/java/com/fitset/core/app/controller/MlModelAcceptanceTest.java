package com.fitset.core.app.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.global.infra.mlmodel.LatestModels;
import com.fitset.global.infra.mlmodel.ModelManifestClient;
import com.fitset.global.infra.mlmodel.ModelUrlSigner;
import com.fitset.global.infra.mlmodel.Platform;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ML 모델 관련 기능")
class MlModelAcceptanceTest extends AcceptanceTestSupport {

    @MockitoBean
    ModelManifestClient modelManifestClient;

    @MockitoBean
    ModelUrlSigner modelUrlSigner;

    @Test
    @DisplayName("최신 모델을 조회하면 200과 서명된 URL 과 최신 여부를 응답한다")
    void getLatestModels() throws Exception {
        // given
        given(modelManifestClient.getLatestModels(Platform.IOS))
                .willReturn(new LatestModels(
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
        given(modelUrlSigner.classifierUrl(anyString()))
                .willAnswer(invocation -> "https://signed.test/" + invocation.getArgument(0));
        given(modelUrlSigner.phaseUrl(anyString()))
                .willAnswer(invocation -> "https://signed.test/" + invocation.getArgument(0));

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
                .andExpect(
                        jsonPath("$.phaseModels[0].metaUrl").value("https://signed.test/ios/001_PUSHUP/v1.1/meta.json"))
                .andExpect(jsonPath("$.phaseModels[0].isUpToDate").value(true));
    }

    @Test
    @DisplayName("토큰이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/models/latest").param("platform", "IOS")).andExpect(status().isUnauthorized());
    }
}
