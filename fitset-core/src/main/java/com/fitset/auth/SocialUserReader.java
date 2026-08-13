package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import com.fitset.user.AuthProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * 소셜 공급자에서 사용자 정보를 읽는다. 공급자별 검증기는 외부 자원 접근이라
 * 비즈니스 계층이 알지 않고, 어느 검증기를 쓸지 고르는 것도 여기서 끝낸다.
 */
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
