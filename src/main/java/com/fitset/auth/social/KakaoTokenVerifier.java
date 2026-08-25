package com.fitset.auth.social;

import com.fitset.auth.social._config.OAuthProperties;
import com.fitset.auth.social.dto.SocialUser;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.AuthProvider;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class KakaoTokenVerifier implements OAuthTokenVerifier {

    private final String userInfoUri;
    private final RestClient restClient;

    public KakaoTokenVerifier(OAuthProperties properties, @Qualifier("oauthRestClient") RestClient restClient) {
        this.userInfoUri = properties.kakao().userInfoUri();
        this.restClient = restClient;
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.KAKAO;
    }

    @Override
    public SocialUser verify(String providerToken) {
        Map<?, ?> body = fetchUserInfo(providerToken);
        Object id = body.get("id");
        if (id == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
        String email = null;
        if (body.get("kakao_account") instanceof Map<?, ?> account && account.get("email") != null) {
            email = account.get("email").toString();
        }
        return new SocialUser(String.valueOf(id), email);
    }

    private Map<?, ?> fetchUserInfo(String providerToken) {
        try {
            Map<?, ?> body = restClient.get()
                    .uri(userInfoUri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + providerToken)
                    .retrieve()
                    .body(Map.class);
            if (body == null) {
                throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
            }
            return body;
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }
}
