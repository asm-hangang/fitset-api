package com.fitset.auth.verifier;

import com.fitset.auth.infra.OAuthTokenVerifier;
import com.fitset.auth.verifier.dto.SocialUser;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.AuthProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
