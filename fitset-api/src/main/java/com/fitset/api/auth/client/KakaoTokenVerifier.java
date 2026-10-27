package com.fitset.api.auth.client;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialIdentity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetServerErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.common.exception.errorcode.ServerErrorCode;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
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
    public SocialIdentity verify(String providerToken) {
        Map<?, ?> body = fetchUserInfo(providerToken);
        Object id = body.get("id");
        if (id == null) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
        }
        String email = "kakao_" + id + "@fitset.invalid";
        if (body.get("kakao_account") instanceof Map<?, ?> account && account.get("email") != null) {
            email = account.get("email").toString();
        }
        return new SocialIdentity(String.valueOf(id), email);
    }

    private Map<?, ?> fetchUserInfo(String providerToken) {
        try {
            Map<?, ?> body = restClient.get()
                    .uri(userInfoUri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + providerToken)
                    .retrieve()
                    .body(Map.class);
            if (body == null) {
                throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID);
            }
            return body;
        } catch (HttpClientErrorException e) {
            throw new FitsetClientErrorException(ClientErrorCode.AUTH_TOKEN_INVALID, e);
        } catch (RestClientException e) {
            throw new FitsetServerErrorException(ServerErrorCode.AUTH_PROVIDER_UNAVAILABLE, e);
        }
    }
}
