package com.fitset.core.auth.infra;

import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.code.InitializationErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.test-login")
public record TestLoginProperties(String providerUserId, String key) {

    public TestLoginProperties {
        if (StringUtils.isBlank(providerUserId)) {
            throw new FitsetInitializationException(InitializationErrorCode.TEST_LOGIN_PROVIDER_USER_ID_EMPTY);
        }
        if (StringUtils.isBlank(key)) {
            throw new FitsetInitializationException(InitializationErrorCode.TEST_LOGIN_KEY_EMPTY);
        }
    }

    public boolean matchesKey(@Nullable String candidate) {
        if (candidate == null) {
            return false;
        }

        return MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), candidate.getBytes(StandardCharsets.UTF_8));
    }
}
