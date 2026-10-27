package com.fitset.core.domain.exercise;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.media")
public record MediaProperties(String baseUrl, String bucket) {

    public MediaProperties {
        if (StringUtils.isAnyBlank(baseUrl, bucket)) {
            throw new FitsetInitializationException(InitializationErrorCode.MEDIA_PROPERTIES_EMPTY);
        }
    }

    public String url(String key) {
        return baseUrl + "/" + key;
    }
}
