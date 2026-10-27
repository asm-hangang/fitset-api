package com.fitset.api.appconfig.controller;

import com.fitset.api.appconfig.usecase.GetAppConfigUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AppConfigController {

    private final GetAppConfigUseCase getAppConfigUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/app-config")
    public GetAppConfigUseCase.Output getAppConfig() {
        return getAppConfigUseCase.execute();
    }
}
