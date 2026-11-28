package com.fitset.core.app.infra;

import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.code.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.ml-model")
public record MlModelProperties(String env, String classifierBucket, String phaseBucket) {

    public MlModelProperties {
        if (StringUtils.isAnyBlank(env, classifierBucket, phaseBucket)) {
            throw new FitsetInitializationException(InitializationErrorCode.ML_MODEL_PROPERTIES_EMPTY);
        }
    }
}
