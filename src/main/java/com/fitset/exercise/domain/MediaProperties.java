package com.fitset.exercise.domain;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.media")
public record MediaProperties(String baseUrl) {

    public MediaProperties {
        if (StringUtils.isBlank(baseUrl)) {
            throw new FitsetInitializationException(InitializationErrorCode.MEDIA_BASE_URL_EMPTY);
        }
    }

    public String url(String key) {
        return baseUrl + "/" + key;
    }
}
