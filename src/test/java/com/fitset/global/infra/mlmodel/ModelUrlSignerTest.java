package com.fitset.global.infra.mlmodel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@DisplayName("모델 URL 서명기")
class ModelUrlSignerTest {

    private final S3Presigner presigner = S3Presigner.builder()
            .region(Region.AP_NORTHEAST_2)
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("access", "secret")))
            .build();
    private final ModelUrlSigner signer = new ModelUrlSigner(
            presigner,
            new MlModelProperties("https://ml.test", "dev", "fitset-models", "fitset-phase-models"));

    @AfterEach
    void tearDown() {
        presigner.close();
    }

    @Nested
    @DisplayName("S3 키를 1 시간짜리 presigned URL 로 바꿀 때")
    class Sign {

        @Test
        @DisplayName("분류 모델은 분류 모델 버킷으로 서명한다")
        void signsClassifierWithClassifierBucket() {
            // when
            String url = signer.classifierUrl("ios/v1.3/FitSet.mlpackage.zip");

            // then
            assertThat(url)
                    .startsWith("https://fitset-models.s3.ap-northeast-2.amazonaws.com/ios/v1.3/FitSet.mlpackage.zip?")
                    .contains("X-Amz-Expires=3600")
                    .contains("X-Amz-Signature=");
        }

        @Test
        @DisplayName("랩카운팅 모델은 랩카운팅 모델 버킷으로 서명한다")
        void signsRepCounterWithRepCounterBucket() {
            // when
            String url = signer.phaseUrl("ios/001_PUSHUP/v1.1/meta.json");

            // then
            assertThat(url)
                    .startsWith("https://fitset-phase-models.s3.ap-northeast-2.amazonaws.com/ios/001_PUSHUP/v1.1/meta.json?")
                    .contains("X-Amz-Expires=3600");
        }
    }
}
