package com.fitset.admin.controller;

import com.fitset.admin.dto.UpdateAppConfigRequest;
import com.fitset.appconfig.dto.AppConfigResponse;
import com.fitset.appconfig.service.AppConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminAppConfigController {

    private final AppConfigService appConfigService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/app-config")
    public AppConfigResponse getAppConfig() {
        return appConfigService.getAppConfig();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/app-config")
    public void updateAppConfig(@Valid @RequestBody UpdateAppConfigRequest request) {
        appConfigService.updateAppConfig(request);
    }
}
