package com.fitset.auth.config;

import com.fitset.auth.oauth.OAuthProperties;
import com.fitset.auth.token.AccessTokenProvider;
import com.fitset.auth.token.JwtProperties;
import com.fitset.auth.token.RefreshTokenGenerator;
import com.fitset.auth.web.LoginUserArgumentResolver;
import com.fitset.client.oauth.GoogleTokenVerifier;
import com.fitset.client.oauth.KakaoTokenVerifier;
import com.fitset.support.jwt.JwtProvider;
import com.fitset.support.jwt.RsaKeyProvider;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, OAuthProperties.class})
@RequiredArgsConstructor
public class AuthConfig implements WebMvcConfigurer {

    private final LoginUserArgumentResolver loginUserArgumentResolver;

    // core 와 기술 모듈은 스프링을 모르므로, 조립은 실행 모듈이 맡는다.
    @Bean
    public RsaKeyProvider rsaKeyProvider(JwtProperties properties) {
        return new RsaKeyProvider(properties.privateKey(), properties.keyId());
    }

    @Bean
    public AccessTokenProvider accessTokenProvider(RsaKeyProvider rsaKeyProvider, JwtProperties properties) {
        return new JwtProvider(rsaKeyProvider, properties.accessTokenTtl());
    }

    @Bean
    public RefreshTokenGenerator refreshTokenGenerator(JwtProperties properties) {
        return new RefreshTokenGenerator(properties.refreshTokenTtl());
    }

    @Bean
    public KakaoTokenVerifier kakaoTokenVerifier(OAuthProperties properties) {
        return new KakaoTokenVerifier(properties.kakao().userInfoUri());
    }

    @Bean
    public GoogleTokenVerifier googleTokenVerifier(OAuthProperties properties) {
        return new GoogleTokenVerifier(properties.google().certsUri(), properties.google().clientId());
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(loginUserArgumentResolver);
    }
}
