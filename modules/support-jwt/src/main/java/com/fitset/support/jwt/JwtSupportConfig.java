package com.fitset.support.jwt;

import com.fitset.auth.token.AccessTokenProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 실행 모듈이 이 모듈을 runtimeOnly 로 의존하므로 빈 등록은 모듈이 스스로 한다.
 * 스프링을 아는 클래스는 이 설정 하나로 제한하고, 나머지는 평범한 클래스로 둔다.
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtSupportConfig {

    @Bean
    public RsaKeyProvider rsaKeyProvider(JwtProperties properties) {
        return new RsaKeyProvider(properties.privateKey(), properties.keyId());
    }

    @Bean
    public AccessTokenProvider accessTokenProvider(RsaKeyProvider rsaKeyProvider, JwtProperties properties) {
        return new JwtProvider(rsaKeyProvider, properties.accessTokenTtl());
    }
}
