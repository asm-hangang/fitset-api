package com.fitset.api.mlmodel.mapper;

import static java.util.stream.Collectors.toMap;

import com.fitset.api.mlmodel.GetLatestModelsUseCase.Output;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public final class GetLatestModelsMapper {

    private GetLatestModelsMapper() {
    }

    public static Output toOutput(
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

        return new Output(
                classifier == null ? null : new Output.Classifier(
                        classifier.latestVersion(),
                        signer.classifierUrl(classifier.modelUrl()),
                        classifier.metaUrl(),
                        classifier.updatedAt(),
                        classifier.latestVersion().equals(classifierVersion)),
                latestModels.phaseModels().stream()
                        .map(phaseModel -> new Output.PhaseModel(
                                phaseModel.exerciseClass(),
                                phaseModel.latestVersion(),
                                signer.phaseUrl(phaseModel.modelUrl()),
                                signer.phaseUrl(phaseModel.metaUrl()),
                                phaseModel.updatedAt(),
                                phaseModel.latestVersion().equals(phaseVersionByClass.get(phaseModel.exerciseClass()))))
                        .toList());
    }
}
