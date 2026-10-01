package com.fitset.mlmodel.client;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.ml-model")
public record MlModelProperties(
        String serverBaseUrl,
        String env,
        String classifierBucket,
        String phaseBucket
) {

    public MlModelProperties {
        if (serverBaseUrl == null || serverBaseUrl.isBlank()
                || env == null || env.isBlank()
                || classifierBucket == null || classifierBucket.isBlank()
                || phaseBucket == null || phaseBucket.isBlank()) {
            throw new FitsetInitializationException(InitializationErrorCode.ML_MODEL_PROPERTIES_EMPTY);
        }
    }
}
