package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import com.fitset.user.AuthProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class SocialUserReader {

    private final List<OAuthTokenVerifier> tokenVerifiers;

    public SocialUser read(AuthProvider provider, String providerToken) {
        return verifierFor(provider).verify(providerToken);
    }

    private OAuthTokenVerifier verifierFor(AuthProvider provider) {
        return tokenVerifiers.stream()
                .filter(verifier -> verifier.supports(provider))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED));
    }
}
