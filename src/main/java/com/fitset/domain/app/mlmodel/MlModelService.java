package com.fitset.domain.app.mlmodel;

import com.fitset.api.dto.LatestModelsResponse;
import com.fitset.global.infra.mlmodel.LatestModels;
import com.fitset.global.infra.mlmodel.MlServerClient;
import com.fitset.global.infra.mlmodel.ModelUrlSigner;
import com.fitset.global.infra.mlmodel.Platform;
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
