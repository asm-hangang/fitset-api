package com.fitset.global.infra.oauth;

import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.domain.auth.account.SocialIdentity;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SocialIdentityVerifier {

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
