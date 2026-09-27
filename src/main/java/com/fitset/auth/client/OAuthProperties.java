package com.fitset.auth.client;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.oauth")
public record OAuthProperties(
        Kakao kakao,
        Google google
) {

    public OAuthProperties {
        if (kakao == null) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_KAKAO_PROPERTIES_EMPTY);
        }
        if (google == null) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_PROPERTIES_EMPTY);
        }
    }

    public record Kakao(
            String userInfoUri,
            String unlinkUri,
            String adminKey
    ) {

        public Kakao {
            if (userInfoUri == null || userInfoUri.isBlank() || unlinkUri == null || unlinkUri.isBlank()) {
                throw new FitsetInitializationException(InitializationErrorCode.OAUTH_KAKAO_PROPERTIES_EMPTY);
            }
        }
    }

    public record Google(
            String certsUri,
            String clientId
    ) {

        public Google {
            if (certsUri == null || certsUri.isBlank()) {
                throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_PROPERTIES_EMPTY);
            }
        }
    }
}
