package com.fitset.global.infra.mlmodel;

import com.fitset.global.error.FitsetInitializationException;
import com.fitset.global.error.InitializationErrorCode;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.ml-model")
public record MlModelProperties(
        String serverBaseUrl,
        String env,
        String classifierBucket,
        String phaseBucket
) {

    public MlModelProperties {
        if (StringUtils.isAnyBlank(serverBaseUrl, env, classifierBucket, phaseBucket)) {
            throw new FitsetInitializationException(InitializationErrorCode.ML_MODEL_PROPERTIES_EMPTY);
        }
    }
}
