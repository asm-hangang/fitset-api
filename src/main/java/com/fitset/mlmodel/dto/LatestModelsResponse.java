package com.fitset.mlmodel.dto;

import static java.util.stream.Collectors.toMap;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitset.mlmodel.client.LatestModels;
import com.fitset.mlmodel.client.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record LatestModelsResponse(
        InnerClassifierResponse classifier,
        List<InnerPhaseModelResponse> phaseModels
) {

    public static LatestModelsResponse of(
            LatestModels latestModels,
            String classifierVersion,
            List<String> phaseVersions,
            ModelUrlSigner signer
    ) {
        Map<String, String> phaseVersionByClass = phaseVersions.stream()
                .map(phaseVersion -> phaseVersion.split(":", 2))
                .filter(pair -> pair.length == 2)
                .collect(toMap(pair -> pair[0], pair -> pair[1], (first, second) -> second));
        LatestModels.Classifier classifier = latestModels.classifier();

        return new LatestModelsResponse(
                classifier == null ? null : new InnerClassifierResponse(
                        classifier.latestVersion(),
                        signer.classifierUrl(classifier.modelUrl()),
                        classifier.metaUrl(),
                        classifier.updatedAt(),
                        classifier.latestVersion().equals(classifierVersion)
                ),
                latestModels.phaseModels().stream()
                        .map(phaseModel -> new InnerPhaseModelResponse(
                                phaseModel.exerciseClass(),
                                phaseModel.latestVersion(),
                                signer.phaseUrl(phaseModel.modelUrl()),
                                signer.phaseUrl(phaseModel.metaUrl()),
                                phaseModel.updatedAt(),
                                phaseModel.latestVersion().equals(phaseVersionByClass.get(phaseModel.exerciseClass()))
                        ))
                        .toList()
        );
    }

    public record InnerClassifierResponse(
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt,
            boolean isUpToDate
    ) {
    }

    public record InnerPhaseModelResponse(
            @JsonProperty("class") String exerciseClass,
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt,
            boolean isUpToDate
    ) {
    }
}
