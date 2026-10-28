package com.fitset.api.mlmodel;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitset.api.mlmodel.mapper.GetLatestModelsMapper;
import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GetLatestModelsUseCase {

    private final MlServerClient mlServerClient;
    private final ModelUrlSigner modelUrlSigner;

    public record Input(
            Platform platform,
            @Nullable String classifierVersion,
            List<String> phaseVersions
    ) {
    }

    public record Output(
            @Nullable Classifier classifier,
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

        return GetLatestModelsMapper.toOutput(latestModels, input.classifierVersion(), input.phaseVersions(), modelUrlSigner);
    }
}
