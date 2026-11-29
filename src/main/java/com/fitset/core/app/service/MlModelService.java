package com.fitset.core.app.service;

import com.fitset.core.app.domain.Platform;
import com.fitset.core.app.dto.LatestModelsResponse;
import com.fitset.core.app.infra.LatestModels;
import com.fitset.core.app.infra.ModelManifestClient;
import com.fitset.core.app.infra.ModelUrlSigner;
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
            Platform platform, @Nullable String classifierVersion, List<String> phaseVersions) {
        LatestModels latestModels = modelManifestClient.getLatestModels(platform);

        return LatestModelsResponse.of(latestModels, classifierVersion, phaseVersions, modelUrlSigner);
    }
}
