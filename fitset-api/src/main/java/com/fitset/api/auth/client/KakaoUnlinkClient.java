package com.fitset.api.auth.client;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import com.fitset.core.domain.common.exception.errorcode.InitializationErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
public class KakaoUnlinkClient {

    private final String unlinkUri;
    private final String adminKey;
    private final RestClient restClient;

    public KakaoUnlinkClient(
            OAuthProperties properties,
            @Qualifier("oauthRestClient") RestClient restClient,
            Environment environment
    ) {
        String adminKey = properties.kakao().adminKey();
        if (environment.matchesProfiles("dev | prod") && StringUtils.isBlank(adminKey)) {
            throw new FitsetInitializationException(InitializationErrorCode.OAUTH_KAKAO_ADMIN_KEY_EMPTY);
        }
        this.unlinkUri = properties.kakao().unlinkUri();
        this.adminKey = adminKey;
        this.restClient = restClient;
    }

    public void unlink(String providerUserId) {
        if (StringUtils.isBlank(adminKey)) {
            return;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("target_id_type", "user_id");
        form.add("target_id", providerUserId);
        try {
            restClient.post()
                    .uri(unlinkUri)
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.error("카카오 연결 끊기 실패: providerUserId={}, {}", providerUserId, e.getMessage());
        }
    }
}
