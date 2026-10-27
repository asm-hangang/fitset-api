package com.fitset.api.mlmodel.usecase.output;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitset.api.mlmodel.client.LatestModels;
import com.fitset.api.mlmodel.client.ModelUrlSigner;
import java.time.Instant;

public record PhaseModelOutput(
        @JsonProperty("class") String exerciseClass,
        String latestVersion,
        String modelUrl,
        String metaUrl,
        Instant updatedAt,
        boolean isUpToDate
) {

    public static PhaseModelOutput of(LatestModels.PhaseModel phaseModel, String appVersion, ModelUrlSigner signer) {
        return new PhaseModelOutput(
                phaseModel.exerciseClass(),
                phaseModel.latestVersion(),
                signer.phaseUrl(phaseModel.modelUrl()),
                signer.phaseUrl(phaseModel.metaUrl()),
                phaseModel.updatedAt(),
                phaseModel.latestVersion().equals(appVersion));
    }
}
