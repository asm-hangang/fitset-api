package com.fitset.auth.social;

import com.fitset.auth.account.AuthProvider;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED));
    }
}
