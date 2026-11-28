package com.fitset.core.app.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.core.app.domain.Platform;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import tools.jackson.databind.json.JsonMapper;

@DisplayName("모델 배포 정보 클라이언트")
class ModelManifestClientTest {

    private final S3Client s3Client = mock(S3Client.class);
    private final ModelManifestClient client = new ModelManifestClient(
            s3Client,
            JsonMapper.builder().build(),
            new MlModelProperties("dev", "fitset-models", "fitset-phase-models"));

    @Nested
    @DisplayName("플랫폼별 최신 모델을 물을 때")
    class GetLatestModel {

        @Test
        @DisplayName("모델 버킷에서 배포 환경과 소문자 플랫폼의 배포 정보 파일을 읽는다")
        void readsManifestOfEnvAndLowercasePlatform() {
            // given
            given(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                    .willReturn(ResponseBytes.fromByteArray(
                            GetObjectResponse.builder().build(),
                            """
                            {
                              "env": "dev",
                              "classifier": {
                                "latestVersion": "v1.3",
                                "modelUrl": "ios/v1.3/FitSet.mlpackage.zip",
                                "metaUrl": "https://cdn.test/models/class-mapping.json",
                                "updatedAt": "2026-09-26T09:00:00Z"
                              },
                              "phaseModels": [
                                {
                                  "class": "PUSHUP",
                                  "latestVersion": "v1.1",
                                  "modelUrl": "ios/001_PUSHUP/v1.1/FitSetPhase.mlpackage.zip",
                                  "metaUrl": "ios/001_PUSHUP/v1.1/meta.json",
                                  "updatedAt": "2026-09-27T01:00:00Z"
                                }
                              ]
                            }
                            """
                                    .getBytes(StandardCharsets.UTF_8)));

            // when
            LatestModels latestModels = client.getLatestModels(Platform.IOS);

            // then
            verify(s3Client)
                    .getObjectAsBytes(GetObjectRequest.builder()
                            .bucket("fitset-models")
                            .key("deployments/dev/ios.json")
                            .build());
            assertThat(latestModels.classifier().latestVersion()).isEqualTo("v1.3");
            assertThat(latestModels.classifier().updatedAt()).isEqualTo(Instant.parse("2026-09-26T09:00:00Z"));
            assertThat(latestModels.phaseModels()).singleElement().satisfies(phaseModel -> {
                assertThat(phaseModel.exerciseClass()).isEqualTo("PUSHUP");
                assertThat(phaseModel.metaUrl()).isEqualTo("ios/001_PUSHUP/v1.1/meta.json");
            });
        }

        @Test
        @DisplayName("배포 정보 파일이 없으면 배포된 모델이 없는 것으로 본다")
        void treatsMissingManifestAsNotDeployed() {
            // given
            given(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                    .willThrow(NoSuchKeyException.builder().message("missing").build());

            // when
            LatestModels latestModels = client.getLatestModels(Platform.ANDROID);

            // then
            assertThat(latestModels.classifier()).isNull();
            assertThat(latestModels.phaseModels()).isEmpty();
        }
    }
}
