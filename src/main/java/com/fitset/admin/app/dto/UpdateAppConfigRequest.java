package com.fitset.admin.app.dto;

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
}
