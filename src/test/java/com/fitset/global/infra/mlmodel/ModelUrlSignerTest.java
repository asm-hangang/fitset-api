package com.fitset.global.infra.mlmodel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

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
    class 모델_파일의_S3_키를_1시간짜리_presigned_URL_로_바꾼다 {

        @Test
        void 분류_모델은_분류_모델_버킷으로_서명한다() {
            // when
            String url = signer.classifierUrl("ios/v1.3/FitSet.mlpackage.zip");

            // then
            assertThat(url)
                    .startsWith("https://fitset-models.s3.ap-northeast-2.amazonaws.com/ios/v1.3/FitSet.mlpackage.zip?")
                    .contains("X-Amz-Expires=3600")
                    .contains("X-Amz-Signature=");
        }

        @Test
        void 랩카운팅_모델은_랩카운팅_모델_버킷으로_서명한다() {
            // when
            String url = signer.phaseUrl("ios/001_PUSHUP/v1.1/meta.json");

            // then
            assertThat(url)
                    .startsWith("https://fitset-phase-models.s3.ap-northeast-2.amazonaws.com/ios/001_PUSHUP/v1.1/meta.json?")
                    .contains("X-Amz-Expires=3600");
        }
    }
}
