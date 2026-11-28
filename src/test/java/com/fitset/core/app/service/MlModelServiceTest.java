package com.fitset.core.app.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.fitset.core.app.dto.LatestModelsResponse;
import com.fitset.global.infra.mlmodel.LatestModels;
import com.fitset.global.infra.mlmodel.ModelManifestClient;
import com.fitset.global.infra.mlmodel.ModelUrlSigner;
import com.fitset.global.infra.mlmodel.Platform;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ML 모델 서비스")
class MlModelServiceTest {

    private final ModelUrlSigner signer = mock(ModelUrlSigner.class);
    private final ModelManifestClient modelManifestClient = mock(ModelManifestClient.class);

    private final LatestModels latestModels = new LatestModels(
            new LatestModels.Classifier(
                    "v1.3",
                    "ios/v1.3/FitSet.mlpackage.zip",
                    "https://cdn.test/models/class-mapping.json",
                    Instant.parse("2026-09-26T09:00:00Z")),
            List.of(
                    new LatestModels.PhaseModel(
                            "PUSHUP",
                            "v1.1",
                            "ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip",
                            "ios/001_PUSHUP/v1.1/meta.json",
                            Instant.parse("2026-09-27T01:00:00Z")),
                    new LatestModels.PhaseModel(
                            "SQUAT",
                            "v1.0",
                            "ios/002_SQUAT/v1.0/FitSetPhase.mlpackage.zip",
                            "ios/002_SQUAT/v1.0/meta.json",
                            Instant.parse("2026-09-27T01:00:00Z"))));

    private LatestModelsResponse getLatestModels(
            LatestModels models, String classifierVersion, List<String> phaseVersions) {
        given(modelManifestClient.getLatestModels(Platform.IOS)).willReturn(models);

        return new MlModelService(modelManifestClient, signer)
                .getLatestModels(Platform.IOS, classifierVersion, phaseVersions);
    }

    @BeforeEach
    void setUp() {
        given(signer.classifierUrl(anyString()))
                .willAnswer(invocation -> "signed-classifier/" + invocation.getArgument(0));
        given(signer.phaseUrl(anyString())).willAnswer(invocation -> "signed-phase/" + invocation.getArgument(0));
    }

    @Nested
    @DisplayName("모델 파일 주소를 서명할 때")
    class SignUrls {

        @Test
        @DisplayName("분류 모델 metaUrl 은 공개 주소라 그대로 두고 나머지는 서명한다")
        void keepsMetaUrlAndSignsOthers() {
            // when
            LatestModelsResponse response = getLatestModels(latestModels, null, List.of());

            // then
            assertThat(response.classifier().modelUrl()).isEqualTo("signed-classifier/ios/v1.3/FitSet.mlpackage.zip");
            assertThat(response.classifier().metaUrl()).isEqualTo("https://cdn.test/models/class-mapping.json");
            assertThat(response.phaseModels().getFirst().modelUrl())
                    .isEqualTo("signed-phase/ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip");
            assertThat(response.phaseModels().getFirst().metaUrl())
                    .isEqualTo("signed-phase/ios/001_PUSHUP/v1.1/meta.json");
        }

        @Test
        @DisplayName("배포된 분류 모델이 없으면 classifier 는 null 이다")
        void nullClassifierWhenNotDeployed() {
            // when
            LatestModelsResponse response = getLatestModels(new LatestModels(null, List.of()), "v1.2", List.of());

            // then
            assertThat(response.classifier()).isNull();
            assertThat(response.phaseModels()).isEmpty();
        }
    }

    @Nested
    @DisplayName("최신 버전인지 알려줄 때")
    class UpToDate {

        @Test
        @DisplayName("분류 모델 버전이 같으면 true, 다르면 false 다")
        void trueWhenClassifierVersionSame() {
            assertThat(getLatestModels(latestModels, "v1.3", List.of())
                            .classifier()
                            .isUpToDate())
                    .isTrue();
            assertThat(getLatestModels(latestModels, "v1.4", List.of())
                            .classifier()
                            .isUpToDate())
                    .isFalse();
        }

        @Test
        @DisplayName("분류 모델 버전을 보내지 않으면 false 다")
        void falseWhenClassifierVersionMissing() {
            assertThat(getLatestModels(latestModels, null, List.of())
                            .classifier()
                            .isUpToDate())
                    .isFalse();
        }

        @Test
        @DisplayName("랩카운팅 모델은 종목별로 비교하고 보내지 않은 종목은 false 다")
        void comparesPhaseModelsPerExercise() {
            // when
            LatestModelsResponse response = getLatestModels(latestModels, null, List.of("PUSHUP:v1.1"));

            // then
            assertThat(response.phaseModels())
                    .extracting(
                            LatestModelsResponse.PhaseModelResponse::exerciseClass,
                            LatestModelsResponse.PhaseModelResponse::isUpToDate)
                    .containsExactly(tuple("PUSHUP", true), tuple("SQUAT", false));
        }

        @Test
        @DisplayName("롤백으로 최신 버전이 낮아져도 다르면 false 다")
        void falseWhenDifferentAfterRollback() {
            // when
            LatestModelsResponse response = getLatestModels(latestModels, null, List.of("SQUAT:v1.1"));

            // then
            assertThat(response.phaseModels().get(1).isUpToDate()).isFalse();
        }

        @Test
        @DisplayName("형식이 틀린 항목은 보내지 않은 것으로 본다")
        void treatsMalformedAsMissing() {
            // when
            LatestModelsResponse response = getLatestModels(latestModels, null, List.of("PUSHUP", "SQUAT:v1.0"));

            // then
            assertThat(response.phaseModels())
                    .extracting(LatestModelsResponse.PhaseModelResponse::isUpToDate)
                    .containsExactly(false, true);
        }
    }
}
