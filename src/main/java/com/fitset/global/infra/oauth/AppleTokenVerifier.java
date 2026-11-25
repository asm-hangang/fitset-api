package com.fitset.global.infra.oauth;

import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.global.error.FitsetInitializationException;
import com.fitset.global.error.InitializationErrorCode;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;

public class AppleTokenVerifier extends OidcTokenVerifier {

    private static final Set<String> VALID_ISSUERS = Set.of("https://appleid.apple.com");

    public AppleTokenVerifier(
            OAuthProperties properties,
            @Qualifier("oauthRestClient") RestClient restClient,
            Environment environment
    ) {
        List<String> clientIds = properties.apple().clientIds();
        if (environment.matchesProfiles("dev | prod") && clientIds.isEmpty()) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_APPLE_CLIENT_IDS_EMPTY);
        }
        super(properties.apple().certsUri(), VALID_ISSUERS, Set.copyOf(clientIds), restClient);
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.APPLE;
    }
}
