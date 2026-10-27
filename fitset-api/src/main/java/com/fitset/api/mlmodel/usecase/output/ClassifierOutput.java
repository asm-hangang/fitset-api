package com.fitset.api.mlmodel.usecase.output;

import com.fitset.api.mlmodel.client.LatestModels;
import com.fitset.api.mlmodel.client.ModelUrlSigner;
import java.time.Instant;

public record ClassifierOutput(
        String latestVersion,
        String modelUrl,
        String metaUrl,
        Instant updatedAt,
        boolean isUpToDate
) {

    public static ClassifierOutput of(LatestModels.Classifier classifier, String appVersion, ModelUrlSigner signer) {
        return new ClassifierOutput(
                classifier.latestVersion(),
                signer.classifierUrl(classifier.modelUrl()),
                classifier.metaUrl(),
                classifier.updatedAt(),
                classifier.latestVersion().equals(appVersion));
    }
}
