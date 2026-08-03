package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 카카오 access token을 카카오 사용자 정보 API로 검증한다(client secret 불필요 — 토큰 자체가 인가).
 */
@Component
@RequiredArgsConstructor
public class KakaoTokenVerifier implements OAuthTokenVerifier {

    private final OAuthProperties oAuthProperties;
    private final RestClient.Builder restClientBuilder;

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.KAKAO;
    }

    @Override
    public SocialUser verify(String providerToken) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 카카오 토큰 검증");
    }
}
