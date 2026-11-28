package com.fitset.core.app.domain;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "app_config")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppConfig extends BaseEntity {

    private static final String UNRESTRICTED_VERSION = "0.0.0";
    private static final String DEFAULT_UPDATE_MESSAGE = "새 버전으로 업데이트해 주세요.";
    private static final String VERSION = "\\d+\\.\\d+\\.\\d+";
    private static final int MAX_STORE_URL_LENGTH = 500;
    private static final int MAX_UPDATE_MESSAGE_LENGTH = 200;
    private static final String INITIAL_CONSENT_VERSION = "2026-10-23";
    private static final int MAX_CONSENT_VERSION_LENGTH = 20;

    @Column(name = "android_min_version", nullable = false, length = 20)
    private String androidMinVersion;

    @Column(name = "ios_min_version", nullable = false, length = 20)
    private String iosMinVersion;

    @Column(name = "android_store_url", length = 500)
    private @Nullable String androidStoreUrl;

    @Column(name = "ios_store_url", length = 500)
    private @Nullable String iosStoreUrl;

    @Column(name = "update_message", nullable = false, length = 200)
    private String updateMessage;

    @Column(name = "consent_version", nullable = false, length = 20)
    private String consentVersion;

    public static AppConfig initial() {
        AppConfig config = new AppConfig();
        config.update(
                UNRESTRICTED_VERSION,
                UNRESTRICTED_VERSION,
                null,
                null,
                DEFAULT_UPDATE_MESSAGE,
                INITIAL_CONSENT_VERSION);

        return config;
    }

    public void update(
            String androidMinVersion,
            String iosMinVersion,
            @Nullable String androidStoreUrl,
            @Nullable String iosStoreUrl,
            String updateMessage,
            String consentVersion) {
        verifyMinVersions(androidMinVersion, iosMinVersion);
        verifyStoreUrls(androidStoreUrl, iosStoreUrl);
        verifyUpdateMessage(updateMessage);
        verifyConsentVersion(consentVersion);
        this.androidMinVersion = androidMinVersion;
        this.iosMinVersion = iosMinVersion;
        this.androidStoreUrl = androidStoreUrl;
        this.iosStoreUrl = iosStoreUrl;
        this.updateMessage = updateMessage;
        this.consentVersion = consentVersion;
        markUpdated();
    }

    public void verifyCurrentConsentVersion(String version) {
        if (!consentVersion.equals(version)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
    }

    private static void verifyMinVersions(String androidMinVersion, String iosMinVersion) {
        if (!androidMinVersion.matches(VERSION) || !iosMinVersion.matches(VERSION)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyStoreUrls(@Nullable String androidStoreUrl, @Nullable String iosStoreUrl) {
        if ((androidStoreUrl != null && androidStoreUrl.length() > MAX_STORE_URL_LENGTH)
                || (iosStoreUrl != null && iosStoreUrl.length() > MAX_STORE_URL_LENGTH)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyUpdateMessage(String updateMessage) {
        if (updateMessage.length() > MAX_UPDATE_MESSAGE_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyConsentVersion(String consentVersion) {
        if (consentVersion.length() > MAX_CONSENT_VERSION_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
