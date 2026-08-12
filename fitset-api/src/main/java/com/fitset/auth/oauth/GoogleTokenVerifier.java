package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.client.oauth.GoogleUserClient;
import com.fitset.client.oauth.OAuthClientException;
import com.fitset.client.oauth.OAuthUser;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GoogleTokenVerifier implements OAuthTokenVerifier {

    private final GoogleUserClient googleUserClient;

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.GOOGLE;
    }

    @Override
    public SocialUser verify(String idToken) {
        try {
            OAuthUser oauthUser = googleUserClient.verify(idToken);
            return new SocialUser(oauthUser.providerUserId(), oauthUser.email());
        } catch (OAuthClientException e) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }
}
