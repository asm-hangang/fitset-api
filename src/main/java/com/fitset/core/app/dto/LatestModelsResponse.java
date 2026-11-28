package com.fitset.core.app.dto;

import static java.util.stream.Collectors.toMap;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitset.global.infra.mlmodel.LatestModels;
import com.fitset.global.infra.mlmodel.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public record LatestModelsResponse(
        @Nullable ClassifierResponse classifier,
        List<PhaseModelResponse> phaseModels
) {

    public record ClassifierResponse(
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt,
            boolean isUpToDate
    ) {
    }

    public record PhaseModelResponse(
            @JsonProperty("class") String exerciseClass,
            String latestVersion,
            String modelUrl,
            String metaUrl,
            Instant updatedAt,
            boolean isUpToDate
    ) {
    }

    public static LatestModelsResponse of(
            LatestModels latestModels,
            @Nullable String classifierVersion,
            List<String> phaseVersions,
            ModelUrlSigner signer
    ) {
        Map<String, String> phaseVersionByClass = phaseVersions.stream()
                .map(phaseVersion -> phaseVersion.split(":", 2))
                .filter(pair -> pair.length == 2)
                .collect(toMap(pair -> pair[0], pair -> pair[1], (first, second) -> second));
        LatestModels.Classifier classifier = latestModels.classifier();

        return new LatestModelsResponse(
                classifier == null ? null : toClassifier(classifier, classifierVersion, signer),
                latestModels.phaseModels().stream()
                        .map(phaseModel -> toPhaseModel(
                                phaseModel, phaseVersionByClass.get(phaseModel.exerciseClass()), signer))
                        .toList());
    }

    private static ClassifierResponse toClassifier(
            LatestModels.Classifier classifier,
            @Nullable String classifierVersion,
            ModelUrlSigner signer
    ) {
        return new ClassifierResponse(
                classifier.latestVersion(),
                signer.classifierUrl(classifier.modelUrl()),
                classifier.metaUrl(),
                classifier.updatedAt(),
                classifier.latestVersion().equals(classifierVersion));
    }

    private static PhaseModelResponse toPhaseModel(
            LatestModels.PhaseModel phaseModel,
            @Nullable String phaseVersion,
            ModelUrlSigner signer
    ) {
        return new PhaseModelResponse(
                phaseModel.exerciseClass(),
                phaseModel.latestVersion(),
                signer.phaseUrl(phaseModel.modelUrl()),
                signer.phaseUrl(phaseModel.metaUrl()),
                phaseModel.updatedAt(),
                phaseModel.latestVersion().equals(phaseVersion));
    }
}
