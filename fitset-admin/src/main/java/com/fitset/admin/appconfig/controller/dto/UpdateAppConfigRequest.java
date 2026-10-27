package com.fitset.admin.appconfig.controller.dto;

import com.fitset.admin.appconfig.usecase.AdminUpdateAppConfigUseCase;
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
