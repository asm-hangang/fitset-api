package com.fitset.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateAppConfigRequest(
        @NotBlank @Pattern(regexp = VERSION) String androidMinVersion,
        @NotBlank @Pattern(regexp = VERSION) String iosMinVersion,
        @Size(max = 500) String androidStoreUrl,
        @Size(max = 500) String iosStoreUrl,
        @NotBlank @Size(max = 200) String updateMessage
) {

    private static final String VERSION = "\\d+\\.\\d+\\.\\d+";
}
