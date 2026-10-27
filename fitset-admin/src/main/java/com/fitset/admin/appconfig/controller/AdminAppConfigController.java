package com.fitset.admin.appconfig.controller;

import com.fitset.admin.appconfig.controller.dto.UpdateAppConfigRequest;
import com.fitset.admin.appconfig.usecase.AdminGetAppConfigUseCase;
import com.fitset.admin.appconfig.usecase.AdminUpdateAppConfigUseCase;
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

    private final AdminGetAppConfigUseCase adminGetAppConfigUseCase;
    private final AdminUpdateAppConfigUseCase adminUpdateAppConfigUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/app-config")
    public AdminGetAppConfigUseCase.Output getAppConfig() {
        return adminGetAppConfigUseCase.execute();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/app-config")
    public void updateAppConfig(@Valid @RequestBody UpdateAppConfigRequest request) {
        adminUpdateAppConfigUseCase.execute(request.toInput());
    }
}
