package com.fitset.api.mlmodel.client;

import java.time.Duration;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Component
public class ModelUrlSigner {

    private static final Duration EXPIRATION = Duration.ofHours(1);

    private final S3Presigner presigner;
    private final String classifierBucket;
    private final String phaseBucket;

    public ModelUrlSigner(S3Presigner presigner, MlModelProperties properties) {
        this.presigner = presigner;
        this.classifierBucket = properties.classifierBucket();
        this.phaseBucket = properties.phaseBucket();
    }

    public String classifierUrl(String key) {
        return sign(classifierBucket, key);
    }

    public String phaseUrl(String key) {
        return sign(phaseBucket, key);
    }

    private String sign(String bucket, String key) {
        return presigner.presignGetObject(request -> request
                        .signatureDuration(EXPIRATION)
                        .getObjectRequest(object -> object.bucket(bucket).key(key)))
                .url()
                .toString();
    }
}
