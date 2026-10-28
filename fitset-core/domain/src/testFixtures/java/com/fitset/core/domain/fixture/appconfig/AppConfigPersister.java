package com.fitset.core.domain.fixture.appconfig;

import com.fitset.core.domain.appconfig.AppConfig;
import jakarta.persistence.EntityManager;

public final class AppConfigPersister {

    public static final String ANDROID_STORE_URL = "https://play.google.com/store/apps/details?id=com.fitset.app";
    public static final String UPDATE_MESSAGE = "새 기능을 쓰려면 업데이트가 필요해요.";

    private AppConfigPersister() {}

    public static void persistConfig(EntityManager em, String androidMinVersion, String iosMinVersion) {
        AppConfig config = AppConfig.initial();
        config.update(androidMinVersion, iosMinVersion, ANDROID_STORE_URL, null, UPDATE_MESSAGE, config.getConsentVersion());
        em.persist(config);
        em.flush();
        em.clear();
    }
}
