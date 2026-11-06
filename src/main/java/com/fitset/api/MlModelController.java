package com.fitset.api;

import com.fitset.api.dto.LatestModelsResponse;
import com.fitset.domain.app.mlmodel.MlModelService;
import com.fitset.global.infra.mlmodel.Platform;
import com.fitset.global.security.LoginUser;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MlModelController {

    private final MlModelService mlModelService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/models/latest")
    public LatestModelsResponse getLatestModels(
            @LoginUser UUID loginUserId,
            @RequestParam Platform platform,
            @RequestParam @Nullable String classifierVersion,
            @RequestParam(defaultValue = "") List<String> phaseVersions
    ) {
        return mlModelService.getLatestModels(platform, classifierVersion, phaseVersions);
    }
}
