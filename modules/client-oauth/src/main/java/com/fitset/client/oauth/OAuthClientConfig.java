package com.fitset.client.oauth;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 실행 모듈이 이 모듈을 runtimeOnly 로 의존하므로 빈 등록은 모듈이 스스로 한다.
 * 스프링을 아는 클래스는 이 설정 하나로 제한하고, 나머지는 평범한 클래스로 둔다.
 */
@Configuration
@EnableConfigurationProperties(OAuthProperties.class)
public class OAuthClientConfig {

    @Bean
    public KakaoTokenVerifier kakaoTokenVerifier(OAuthProperties properties) {
        return new KakaoTokenVerifier(properties.kakao().userInfoUri());
    }

    @Bean
    public GoogleTokenVerifier googleTokenVerifier(OAuthProperties properties) {
        return new GoogleTokenVerifier(properties.google().certsUri(), properties.google().clientId());
    }
}
