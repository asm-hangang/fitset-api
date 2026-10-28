package com.fitset.api.mlmodel.usecase;

import static java.util.stream.Collectors.toMap;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetLatestModelsUseCase {

    private final MlServerClient mlServerClient;
    private final ModelUrlSigner modelUrlSigner;

    public record Input(
            Platform platform,
            String classifierVersion,
            List<String> phaseVersions
    ) {
    }

    public record Output(
            Classifier classifier,
            List<PhaseModel> phaseModels
    ) {

        public record Classifier(
                String latestVersion,
                String modelUrl,
                String metaUrl,
                Instant updatedAt,
                boolean isUpToDate
        ) {
        }

        public record PhaseModel(
                @JsonProperty("class") String exerciseClass,
                String latestVersion,
                String modelUrl,
                String metaUrl,
                Instant updatedAt,
                boolean isUpToDate
        ) {
        }
    }

    public Output execute(Input input) {
        LatestModels latestModels = mlServerClient.getLatestModels(input.platform());
        Map<String, String> phaseVersionByClass = input.phaseVersions().stream()
                .map(phaseVersion -> phaseVersion.split(":", 2))
                .filter(pair -> pair.length == 2)
                .collect(toMap(pair -> pair[0], pair -> pair[1], (first, second) -> second));
        LatestModels.Classifier classifier = latestModels.classifier();

        return new Output(
                classifier == null ? null : new Output.Classifier(
                        classifier.latestVersion(),
                        modelUrlSigner.classifierUrl(classifier.modelUrl()),
                        classifier.metaUrl(),
                        classifier.updatedAt(),
                        classifier.latestVersion().equals(input.classifierVersion())),
                latestModels.phaseModels().stream()
                        .map(phaseModel -> new Output.PhaseModel(
                                phaseModel.exerciseClass(),
                                phaseModel.latestVersion(),
                                modelUrlSigner.phaseUrl(phaseModel.modelUrl()),
                                modelUrlSigner.phaseUrl(phaseModel.metaUrl()),
                                phaseModel.updatedAt(),
                                phaseModel.latestVersion().equals(phaseVersionByClass.get(phaseModel.exerciseClass()))))
                        .toList());
    }
}
