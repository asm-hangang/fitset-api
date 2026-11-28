package com.fitset.core.app.service;

import com.fitset.core.app.dto.LatestModelsResponse;
import com.fitset.global.infra.mlmodel.LatestModels;
import com.fitset.global.infra.mlmodel.ModelManifestClient;
import com.fitset.global.infra.mlmodel.ModelUrlSigner;
import com.fitset.global.infra.mlmodel.Platform;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MlModelService {

    private final ModelManifestClient modelManifestClient;
    private final ModelUrlSigner modelUrlSigner;

    public LatestModelsResponse getLatestModels(
            Platform platform,
            @Nullable String classifierVersion,
            List<String> phaseVersions
    ) {
        LatestModels latestModels = modelManifestClient.getLatestModels(platform);

        return LatestModelsResponse.of(latestModels, classifierVersion, phaseVersions, modelUrlSigner);
    }
}
