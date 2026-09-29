package com.fitset.mlmodel.client;

import java.time.Instant;
import java.util.List;

public record LatestModels(
        Classifier classifier,
        List<PhaseModel> phaseModels
) {

    public record Classifier(
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt
    ) {
    }

    public record PhaseModel(
            String className,
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt
    ) {
    }
}
