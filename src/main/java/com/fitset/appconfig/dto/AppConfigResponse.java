package com.fitset.appconfig.dto;

import com.fitset.appconfig.domain.AppConfig;

public record AppConfigResponse(
        String androidMinVersion,
        String iosMinVersion,
        String androidStoreUrl,
        String iosStoreUrl,
        String updateMessage,
        String consentVersion
) {

    public static AppConfigResponse of(AppConfig config, String consentVersion) {
        return new AppConfigResponse(
                config.getAndroidMinVersion(),
                config.getIosMinVersion(),
                config.getAndroidStoreUrl(),
                config.getIosStoreUrl(),
                config.getUpdateMessage(),
                consentVersion);
    }
}
