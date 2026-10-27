package com.fitset.core.domain.auth;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.test-login")
public record TestLoginProperties(String providerUserId) {

    public TestLoginProperties {
        if (StringUtils.isBlank(providerUserId)) {
            throw new FitsetInitializationException(InitializationErrorCode.TEST_LOGIN_PROVIDER_USER_ID_EMPTY);
        }
    }
}
