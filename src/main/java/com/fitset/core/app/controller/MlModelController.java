package com.fitset.core.app.controller;

import com.fitset.core.app.dto.LatestModelsResponse;
import com.fitset.core.app.service.MlModelService;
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
