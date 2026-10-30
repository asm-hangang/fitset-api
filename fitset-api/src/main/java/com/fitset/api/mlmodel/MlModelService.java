package com.fitset.api.mlmodel;

import com.fitset.api.mlmodel.dto.LatestModelsResponse;
import com.fitset.core.domain.mlmodel.Platform;
import com.fitset.core.infra.mlmodel.LatestModels;
import com.fitset.core.infra.mlmodel.MlServerClient;
import com.fitset.core.infra.mlmodel.ModelUrlSigner;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MlModelService {

    private final MlServerClient mlServerClient;
    private final ModelUrlSigner modelUrlSigner;

    public LatestModelsResponse getLatestModels(
            Platform platform,
            @Nullable String classifierVersion,
            List<String> phaseVersions
    ) {
        LatestModels latestModels = mlServerClient.getLatestModels(platform);

        return LatestModelsResponse.of(latestModels, classifierVersion, phaseVersions, modelUrlSigner);
    }
}
