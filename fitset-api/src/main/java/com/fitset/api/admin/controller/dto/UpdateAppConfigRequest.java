package com.fitset.api.admin.controller.dto;

import com.fitset.api.appconfig.usecase.AdminUpdateAppConfigUseCase;
import jakarta.validation.constraints.NotBlank;

public record UpdateAppConfigRequest(
        @NotBlank String androidMinVersion,
        @NotBlank String iosMinVersion,
        String androidStoreUrl,
        String iosStoreUrl,
        @NotBlank String updateMessage
) {

    public AdminUpdateAppConfigUseCase.Input toInput() {
        return new AdminUpdateAppConfigUseCase.Input(
                androidMinVersion, iosMinVersion, androidStoreUrl, iosStoreUrl, updateMessage);
    }
}
