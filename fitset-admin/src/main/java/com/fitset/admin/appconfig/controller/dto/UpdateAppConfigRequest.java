package com.fitset.admin.appconfig.controller.dto;

import com.fitset.admin.appconfig.usecase.AdminUpdateAppConfigUseCase;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

public record UpdateAppConfigRequest(
        @NotBlank String androidMinVersion,
        @NotBlank String iosMinVersion,
        @Nullable String androidStoreUrl,
        @Nullable String iosStoreUrl,
        @NotBlank String updateMessage,
        @NotBlank String consentVersion
) {

    public AdminUpdateAppConfigUseCase.Input toInput() {
        return new AdminUpdateAppConfigUseCase.Input(
                androidMinVersion, iosMinVersion, androidStoreUrl, iosStoreUrl, updateMessage, consentVersion);
    }
}
