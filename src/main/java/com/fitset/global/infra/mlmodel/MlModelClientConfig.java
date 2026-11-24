package com.fitset.global.infra.mlmodel;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@EnableConfigurationProperties(MlModelProperties.class)
@Import({ModelManifestClient.class, ModelUrlSigner.class})
@Configuration(proxyBeanMethods = false)
public class MlModelClientConfig {

    @Bean(destroyMethod = "close")
    public S3Client mlModelS3Client() {
        return S3Client.builder()
                .region(Region.AP_NORTHEAST_2)
                .build();
    }

    @Bean(destroyMethod = "close")
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .region(Region.AP_NORTHEAST_2)
                .build();
    }
}
