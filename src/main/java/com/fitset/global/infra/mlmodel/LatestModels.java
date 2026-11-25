package com.fitset.global.infra.mlmodel;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record LatestModels(
        @Nullable Classifier classifier,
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
            @JsonProperty("class") String exerciseClass,
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt
    ) {
    }
}
