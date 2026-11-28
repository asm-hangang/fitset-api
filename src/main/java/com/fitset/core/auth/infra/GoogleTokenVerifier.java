package com.fitset.core.auth.infra;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.global.exception.FitsetInitializationException;
import com.fitset.global.exception.code.InitializationErrorCode;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;

public class GoogleTokenVerifier extends OidcTokenVerifier {

    private static final Set<String> VALID_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    public GoogleTokenVerifier(
            OAuthProperties properties, @Qualifier("oauthRestClient") RestClient restClient, Environment environment) {
        String clientId = properties.google().clientId();
        if (environment.matchesProfiles("dev | prod") && StringUtils.isBlank(clientId)) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_GOOGLE_CLIENT_ID_EMPTY);
        }
        super(
                properties.google().certsUri(),
                VALID_ISSUERS,
                StringUtils.isBlank(clientId) ? Set.of() : Set.of(clientId),
                restClient);
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.GOOGLE;
    }
}
