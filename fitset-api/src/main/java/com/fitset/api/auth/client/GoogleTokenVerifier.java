package com.fitset.api.auth.client;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GoogleTokenVerifier extends IdTokenVerifier {

    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    public GoogleTokenVerifier(
            OAuthProperties properties,
            @Qualifier("oauthRestClient") RestClient restClient,
            Environment environment
    ) {
        String clientId = properties.google().clientId();
        if (environment.matchesProfiles("dev | prod") && StringUtils.isBlank(clientId)) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_CLIENT_ID_EMPTY);
        }
        super(properties.google().certsUri(), VALID_ISSUERS,
                StringUtils.isBlank(clientId) ? Set.of() : Set.of(clientId), restClient);
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.GOOGLE;
    }
}
