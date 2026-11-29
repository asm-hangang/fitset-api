package com.fitset.core.app.controller;

import com.fitset.core.app.dto.AppConfigResponse;
import com.fitset.core.app.service.AppConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AppConfigController {

    private final AppConfigService appConfigService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/app-config")
    public AppConfigResponse getAppConfig() {
        return appConfigService.getAppConfig();
    }
}
