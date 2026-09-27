package com.fitset.mlmodel.service;

import com.fitset.mlmodel.client.MlServerClient;
import com.fitset.mlmodel.client.ModelUrlSigner;
import com.fitset.mlmodel.domain.Platform;
import com.fitset.mlmodel.dto.LatestModelsResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MlModelService {

    private final MlServerClient mlServerClient;
    private final ModelUrlSigner modelUrlSigner;

    public LatestModelsResponse getLatestModels(Platform platform, String classifierVersion, List<String> phaseVersions) {
        return LatestModelsResponse.of(
                mlServerClient.getLatestModels(platform),
                classifierVersion,
                phaseVersions,
                modelUrlSigner
        );
    }
}
