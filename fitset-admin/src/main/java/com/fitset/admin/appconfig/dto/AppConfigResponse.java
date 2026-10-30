package com.fitset.admin.appconfig.dto;

import com.fitset.core.domain.appconfig.AppConfig;
import org.jspecify.annotations.Nullable;

public record AppConfigResponse(
        String androidMinVersion,
        String iosMinVersion,
        @Nullable String androidStoreUrl,
        @Nullable String iosStoreUrl,
        String updateMessage,
        String consentVersion
) {

    public static AppConfigResponse from(AppConfig config) {
        return new AppConfigResponse(
                config.getAndroidMinVersion(),
                config.getIosMinVersion(),
                config.getAndroidStoreUrl(),
                config.getIosStoreUrl(),
                config.getUpdateMessage(),
                config.getConsentVersion());
    }
}
