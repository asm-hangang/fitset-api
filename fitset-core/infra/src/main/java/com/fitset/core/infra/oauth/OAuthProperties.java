package com.fitset.core.infra.oauth;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.oauth")
public record OAuthProperties(
        Kakao kakao,
        Google google,
        Apple apple
) {

    public OAuthProperties {
        if (kakao == null) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_KAKAO_PROPERTIES_EMPTY);
        }
        if (google == null) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_PROPERTIES_EMPTY);
        }
        if (apple == null) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_APPLE_PROPERTIES_EMPTY);
        }
    }

    public record Kakao(
            String userInfoUri,
            String unlinkUri,
            String adminKey
    ) {

        public Kakao {
            if (StringUtils.isAnyBlank(userInfoUri, unlinkUri)) {
                throw new FitsetInitializationException(InitializationErrorCode.OAUTH_KAKAO_PROPERTIES_EMPTY);
            }
        }
    }

    public record Google(
            String certsUri,
            String clientId
    ) {

        public Google {
            if (StringUtils.isBlank(certsUri)) {
                throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_PROPERTIES_EMPTY);
            }
        }
    }

    public record Apple(
            String certsUri,
            List<String> clientIds,
            String tokenUri,
            String revokeUri,
            String teamId,
            String keyId,
            String privateKey
    ) {

        public Apple {
            if (StringUtils.isAnyBlank(certsUri, tokenUri, revokeUri)) {
                throw new FitsetInitializationException(InitializationErrorCode.OAUTH_APPLE_PROPERTIES_EMPTY);
            }
            clientIds = clientIds == null ? List.of() : List.copyOf(clientIds);
        }
    }
}
