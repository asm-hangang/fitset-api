package com.fitset.core.domain.fixture.appconfig;

import com.fitset.core.domain.appconfig.AppConfig;

public final class AppConfigFixture {

    public static final String ANDROID_STORE_URL = "https://play.google.com/store/apps/details?id=com.fitset.app";
    public static final String UPDATE_MESSAGE = "새 기능을 쓰려면 업데이트가 필요해요.";

    private AppConfigFixture() {}

    public static AppConfig config(String androidMinVersion, String iosMinVersion) {
        AppConfig config = AppConfig.initial();
        config.update(androidMinVersion, iosMinVersion, ANDROID_STORE_URL, null, UPDATE_MESSAGE, config.getConsentVersion());
        return config;
    }
}
