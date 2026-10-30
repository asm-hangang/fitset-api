package com.fitset.global.infra.media;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@EnableConfigurationProperties(MediaProperties.class)
@Import(MediaStorage.class)
@Configuration(proxyBeanMethods = false)
public class MediaStorageConfig {

    @Bean(destroyMethod = "close")
    public S3Client mediaS3Client() {
        return S3Client.builder()
                .region(Region.AP_NORTHEAST_2)
                .build();
    }
}
