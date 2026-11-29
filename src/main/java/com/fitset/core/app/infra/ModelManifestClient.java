package com.fitset.core.app.infra;

import com.fitset.core.app.domain.Platform;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import tools.jackson.databind.json.JsonMapper;

public class ModelManifestClient {

    private static final LatestModels NOT_DEPLOYED = new LatestModels(null, List.of());

    private final S3Client s3Client;
    private final JsonMapper jsonMapper;
    private final String bucket;
    private final String env;

    public ModelManifestClient(
            @Qualifier("mlModelS3Client") S3Client s3Client, JsonMapper jsonMapper, MlModelProperties properties) {
        this.s3Client = s3Client;
        this.jsonMapper = jsonMapper;
        this.bucket = properties.classifierBucket();
        this.env = properties.env();
    }

    public LatestModels getLatestModels(Platform platform) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key("deployments/%s/%s.json".formatted(env, platform.name().toLowerCase(Locale.ROOT)))
                .build();
        try {
            return jsonMapper.readValue(s3Client.getObjectAsBytes(request).asByteArray(), LatestModels.class);
        } catch (NoSuchKeyException e) {
            return NOT_DEPLOYED;
        }
    }
}
