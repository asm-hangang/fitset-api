package com.fitset.admin.exercise.client;

import com.fitset.core.domain.exercise.ImageType;
import com.fitset.core.domain.exercise.MediaProperties;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

@Component
@RequiredArgsConstructor
public class MediaStorage {

    private final S3Client mediaS3Client;
    private final MediaProperties mediaProperties;

    public String upload(String directory, ImageType type, byte[] content) {
        String key = directory + "/" + UUID.randomUUID() + "." + type.getExtension();
        mediaS3Client.putObject(
                request -> request.bucket(mediaProperties.bucket()).key(key).contentType(type.getContentType()),
                RequestBody.fromBytes(content));

        return key;
    }

    public void delete(String key) {
        mediaS3Client.deleteObject(request -> request.bucket(mediaProperties.bucket()).key(key));
    }
}
