package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.client.oauth.KakaoUserClient;
import com.fitset.client.oauth.OAuthClientException;
import com.fitset.client.oauth.OAuthUser;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KakaoTokenVerifier implements OAuthTokenVerifier {

    private final KakaoUserClient kakaoUserClient;

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.KAKAO;
    }

    @Override
    public SocialUser verify(String providerToken) {
        try {
            OAuthUser oauthUser = kakaoUserClient.fetch(providerToken);
            return new SocialUser(oauthUser.providerUserId(), oauthUser.email());
        } catch (OAuthClientException e) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }
}
