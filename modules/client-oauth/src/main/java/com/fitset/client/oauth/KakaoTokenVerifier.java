package com.fitset.client.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class KakaoTokenVerifier implements OAuthTokenVerifier {

    private final String userInfoUri;
    private final RestClient restClient;

    public KakaoTokenVerifier(String userInfoUri) {
        this(userInfoUri, OAuthRestClients.createDefault());
    }

    // 테스트에서 클라이언트를 갈아끼우기 위한 생성자. 이 모듈 밖에서는 쓰지 않는다.
    KakaoTokenVerifier(String userInfoUri, RestClient restClient) {
        this.userInfoUri = userInfoUri;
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
