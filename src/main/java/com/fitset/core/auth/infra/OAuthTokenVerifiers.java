package com.fitset.core.auth.infra;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OAuthTokenVerifiers {

    private final List<OAuthTokenVerifier> tokenVerifiers;

    public SocialIdentity verify(AuthProvider provider, String providerToken) {
        return verifierFor(provider).verify(providerToken);
    }

    private OAuthTokenVerifier verifierFor(AuthProvider provider) {
        return tokenVerifiers.stream()
                .filter(verifier -> verifier.supports(provider))
                .findFirst()
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_PROVIDER_UNSUPPORTED));
    }
}
