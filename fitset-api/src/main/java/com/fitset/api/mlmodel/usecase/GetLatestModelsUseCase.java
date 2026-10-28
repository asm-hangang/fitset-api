package com.fitset.api.mlmodel.usecase;

import static java.util.stream.Collectors.toMap;

import com.fitset.api.mlmodel.usecase.output.ClassifierOutput;
import com.fitset.api.mlmodel.usecase.output.PhaseModelOutput;
import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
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
            ClassifierOutput classifier,
            List<PhaseModelOutput> phaseModels
    ) {

        public static Output of(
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

            return new Output(
                    classifier == null ? null : ClassifierOutput.of(classifier, classifierVersion, signer),
                    latestModels.phaseModels().stream()
                            .map(phaseModel -> PhaseModelOutput.of(
                                    phaseModel, phaseVersionByClass.get(phaseModel.exerciseClass()), signer))
                            .toList());
        }
    }

    public Output execute(Input input) {
        return Output.of(
                mlServerClient.getLatestModels(input.platform()),
                input.classifierVersion(),
                input.phaseVersions(),
                modelUrlSigner);
    }
}
