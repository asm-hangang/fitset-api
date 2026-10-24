package com.fitset.mlmodel.controller;

import com.fitset._config.LoginUser;
import com.fitset.mlmodel.domain.Platform;
import com.fitset.mlmodel.usecase.GetLatestModelsUseCase;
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
public class MlModelController {

    private final GetLatestModelsUseCase getLatestModelsUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/models/latest")
    public GetLatestModelsUseCase.Output getLatestModels(
            @LoginUser UUID loginUserId,
            @RequestParam Platform platform,
            @RequestParam(required = false) String classifierVersion,
            @RequestParam(defaultValue = "") List<String> phaseVersions
    ) {
        return getLatestModelsUseCase.execute(
                new GetLatestModelsUseCase.Input(platform, classifierVersion, phaseVersions));
    }
}
