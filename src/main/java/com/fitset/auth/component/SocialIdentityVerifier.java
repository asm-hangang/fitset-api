package com.fitset.auth.component;

import com.fitset.auth.client.OAuthTokenVerifier;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;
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
