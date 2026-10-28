package com.fitset.core.infra.consent;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.consent")
public record ConsentProperties(String version) {

    public ConsentProperties {
        if (StringUtils.isBlank(version)) {
            throw new FitsetInitializationException(InitializationErrorCode.CONSENT_VERSION_EMPTY);
        }
    }

    public boolean isCurrent(String version) {
        return this.version.equals(version);
    }
}
