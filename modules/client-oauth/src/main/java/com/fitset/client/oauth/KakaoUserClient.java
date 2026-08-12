package com.fitset.client.oauth;

import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class KakaoUserClient {

    private final String userInfoUri;
    private final RestClient restClient;

    public KakaoUserClient(String userInfoUri) {
        this(userInfoUri, OAuthRestClients.createDefault());
    }

    // 테스트에서 클라이언트를 갈아끼우기 위한 생성자. 이 모듈 밖에서는 쓰지 않는다.
    KakaoUserClient(String userInfoUri, RestClient restClient) {
        this.userInfoUri = userInfoUri;
        this.restClient = restClient;
    }

    public OAuthUser fetch(String accessToken) {
        Map<?, ?> body = fetchUserInfo(accessToken);
        Object id = body.get("id");
        if (id == null) {
            throw new OAuthClientException("카카오 사용자 정보에 id 가 없습니다.");
        }
        String email = null;
        if (body.get("kakao_account") instanceof Map<?, ?> account && account.get("email") != null) {
            email = account.get("email").toString();
        }
        return new OAuthUser(String.valueOf(id), email);
    }

    private Map<?, ?> fetchUserInfo(String accessToken) {
        try {
            Map<?, ?> body = restClient.get()
                    .uri(userInfoUri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);
            if (body == null) {
                throw new OAuthClientException("카카오 사용자 정보 응답이 비어 있습니다.");
            }
            return body;
        } catch (RestClientException e) {
            throw new OAuthClientException("카카오 사용자 정보 조회에 실패했습니다.", e);
        }
    }
}
