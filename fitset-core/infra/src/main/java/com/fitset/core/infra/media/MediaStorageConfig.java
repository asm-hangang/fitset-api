package com.fitset.core.infra.media;

import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.infra.FitsetConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@EnableConfigurationProperties(MediaProperties.class)
@Import(MediaStorage.class)
public class MediaStorageConfig implements FitsetConfig {

    @Bean(destroyMethod = "close")
    public S3Client mediaS3Client() {
        return S3Client.builder()
                .region(Region.AP_NORTHEAST_2)
                .build();
    }
}
