package com.fitset.auth.domain;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.test-login")
public record TestLoginProperties(String providerUserId) {

    public TestLoginProperties {
        if (providerUserId == null || providerUserId.isBlank()) {
            throw new FitsetInitializationException(InitializationErrorCode.TEST_LOGIN_PROVIDER_USER_ID_EMPTY);
        }
    }
}
