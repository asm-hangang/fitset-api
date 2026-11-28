package com.fitset.admin.app.controller;

import com.fitset.admin.app.dto.AppConfigResponse;
import com.fitset.admin.app.dto.UpdateAppConfigRequest;
import com.fitset.admin.app.service.AdminAppConfigService;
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

    private final AdminAppConfigService adminAppConfigService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/app-config")
    public AppConfigResponse getAppConfig() {
        return adminAppConfigService.getAppConfig();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/app-config")
    public void updateAppConfig(@Valid @RequestBody UpdateAppConfigRequest request) {
        adminAppConfigService.updateAppConfig(request);
    }
}
