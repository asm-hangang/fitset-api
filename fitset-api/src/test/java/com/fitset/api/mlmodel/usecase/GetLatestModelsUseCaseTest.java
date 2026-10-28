package com.fitset.api.mlmodel.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class GetLatestModelsUseCaseTest {

    private final ModelUrlSigner signer = mock(ModelUrlSigner.class);
    private final MlServerClient mlServerClient = mock(MlServerClient.class);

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

    private GetLatestModelsUseCase.Output 조회(LatestModels models, String classifierVersion, List<String> phaseVersions) {
        given(mlServerClient.getLatestModels(Platform.IOS)).willReturn(models);

        return new GetLatestModelsUseCase(mlServerClient, signer)
                .execute(new GetLatestModelsUseCase.Input(Platform.IOS, classifierVersion, phaseVersions));
    }

    @BeforeEach
    void setUp() {
        given(signer.classifierUrl(anyString())).willAnswer(invocation -> "signed-classifier/" + invocation.getArgument(0));
        given(signer.phaseUrl(anyString())).willAnswer(invocation -> "signed-phase/" + invocation.getArgument(0));
    }

    @Nested
    class 모델_파일은_presigned_URL_로_바꿔_내려준다 {

        @Test
        void 분류_모델_metaUrl_은_공개_주소라_그대로_두고_나머지는_서명한다() {
            // when
            GetLatestModelsUseCase.Output response = 조회(latestModels, null, List.of());

            // then
            assertThat(response.classifier().modelUrl()).isEqualTo("signed-classifier/ios/v1.3/FitSet.mlpackage.zip");
            assertThat(response.classifier().metaUrl()).isEqualTo("https://cdn.test/models/class-mapping.json");
            assertThat(response.phaseModels().getFirst().modelUrl())
                    .isEqualTo("signed-phase/ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip");
            assertThat(response.phaseModels().getFirst().metaUrl()).isEqualTo("signed-phase/ios/001_PUSHUP/v1.1/meta.json");
        }

        @Test
        void 배포된_분류_모델이_없으면_classifier_는_null() {
            // when
            GetLatestModelsUseCase.Output response = 조회(new LatestModels(null, List.of()), "v1.2", List.of());

            // then
            assertThat(response.classifier()).isNull();
            assertThat(response.phaseModels()).isEmpty();
        }
    }

    @Nested
    class 앱이_보낸_버전이_최신_버전과_같은지_알려준다 {

        @Test
        void 분류_모델_버전이_같으면_true_다르면_false() {
            assertThat(조회(latestModels, "v1.3", List.of()).classifier().isUpToDate()).isTrue();
            assertThat(조회(latestModels, "v1.4", List.of()).classifier().isUpToDate()).isFalse();
        }

        @Test
        void 분류_모델_버전을_보내지_않으면_false() {
            assertThat(조회(latestModels, null, List.of()).classifier().isUpToDate()).isFalse();
        }

        @Test
        void 랩카운팅_모델은_종목별로_비교하고_보내지_않은_종목은_false() {
            // when
            GetLatestModelsUseCase.Output response = 조회(latestModels, null, List.of("PUSHUP:v1.1"));

            // then
            assertThat(response.phaseModels())
                    .extracting(GetLatestModelsUseCase.Output.PhaseModel::exerciseClass,
                            GetLatestModelsUseCase.Output.PhaseModel::isUpToDate)
                    .containsExactly(
                            tuple("PUSHUP", true),
                            tuple("SQUAT", false));
        }

        @Test
        void 롤백으로_최신_버전이_낮아져도_다르면_false() {
            // when
            GetLatestModelsUseCase.Output response = 조회(latestModels, null, List.of("SQUAT:v1.1"));

            // then
            assertThat(response.phaseModels().get(1).isUpToDate()).isFalse();
        }

        @Test
        void 형식이_틀린_항목은_보내지_않은_것으로_본다() {
            // when
            GetLatestModelsUseCase.Output response = 조회(latestModels, null, List.of("PUSHUP", "SQUAT:v1.0"));

            // then
            assertThat(response.phaseModels())
                    .extracting(GetLatestModelsUseCase.Output.PhaseModel::isUpToDate)
                    .containsExactly(false, true);
        }
    }
}
