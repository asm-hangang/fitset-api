package com.fitset.auth.client;

import com.fitset._common.exception.custom.FitsetInitializationException;
import com.fitset._common.exception.errorcode.InitializationErrorCode;
import com.fitset.auth.domain.AuthProvider;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AppleTokenVerifier extends IdTokenVerifier {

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
