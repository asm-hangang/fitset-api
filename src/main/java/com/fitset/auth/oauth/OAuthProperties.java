package com.fitset.auth.oauth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 소셜 공급자별 사용자 정보 조회 엔드포인트. {@code fitset.oauth.*} 로 주입한다.
 */
@ConfigurationProperties(prefix = "fitset.oauth")
public record OAuthProperties(Provider kakao, Provider google) {

    public record Provider(String userInfoUri) {
    }
}
