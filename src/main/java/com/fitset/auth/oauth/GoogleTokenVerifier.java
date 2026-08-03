package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class GoogleTokenVerifier implements OAuthTokenVerifier {

    private final String userInfoUri;
    private final RestClient restClient;

    public GoogleTokenVerifier(OAuthProperties properties, RestClient.Builder restClientBuilder) {
        this.userInfoUri = properties.google().userInfoUri();
        this.restClient = restClientBuilder.build();
    }

    @Override
    public boolean supports(AuthProvider provider) {
        return provider == AuthProvider.GOOGLE;
    }

    @Override
    public SocialUser verify(String providerToken) {
        Map<?, ?> body = fetchUserInfo(providerToken);
        Object sub = body.get("sub");
        if (sub == null) {
            throw new BusinessException(ErrorCode.AUTH_TOKEN_INVALID);
        }
        Object email = body.get("email");
        return new SocialUser(sub.toString(), email == null ? null : email.toString());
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
