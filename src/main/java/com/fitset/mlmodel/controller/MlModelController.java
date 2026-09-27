package com.fitset.mlmodel.controller;

import com.fitset._config.LoginUser;
import com.fitset.mlmodel.domain.Platform;
import com.fitset.mlmodel.dto.LatestModelsResponse;
import com.fitset.mlmodel.service.MlModelService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MlModelController implements MlModelApi {

    private final MlModelService mlModelService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/models/latest")
    public LatestModelsResponse getLatestModels(
            @LoginUser UUID loginUserId,
            @RequestParam Platform platform,
            @RequestParam(required = false) String classifierVersion,
            @RequestParam(defaultValue = "") List<String> phaseVersions
    ) {
        return mlModelService.getLatestModels(platform, classifierVersion, phaseVersions);
    }
}
