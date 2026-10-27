package com.fitset.api.admin.controller;

import com.fitset.api.admin.controller.dto.UpdateAppConfigRequest;
import com.fitset.api.appconfig.usecase.AdminUpdateAppConfigUseCase;
import com.fitset.api.appconfig.usecase.GetAppConfigUseCase;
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

    private final GetAppConfigUseCase getAppConfigUseCase;
    private final AdminUpdateAppConfigUseCase adminUpdateAppConfigUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/app-config")
    public GetAppConfigUseCase.Output getAppConfig() {
        return getAppConfigUseCase.execute();
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/admin/app-config")
    public void updateAppConfig(@Valid @RequestBody UpdateAppConfigRequest request) {
        adminUpdateAppConfigUseCase.execute(request.toInput());
    }
}
