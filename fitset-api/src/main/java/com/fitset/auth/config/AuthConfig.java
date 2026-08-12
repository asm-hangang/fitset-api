package com.fitset.auth.config;

import com.fitset.auth.oauth.OAuthProperties;
import com.fitset.auth.token.JwtProperties;
import com.fitset.auth.web.LoginUserArgumentResolver;
import com.fitset.client.oauth.GoogleUserClient;
import com.fitset.client.oauth.KakaoUserClient;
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

    // 기술 모듈의 클래스는 스프링을 모르므로, 빈 등록은 실행 모듈이 맡는다.
    @Bean
    public RsaKeyProvider rsaKeyProvider(JwtProperties properties) {
        return new RsaKeyProvider(properties.privateKey(), properties.keyId());
    }

    @Bean
    public JwtProvider jwtProvider(RsaKeyProvider rsaKeyProvider, JwtProperties properties) {
        return new JwtProvider(rsaKeyProvider, properties.accessTokenTtl());
    }

    @Bean
    public KakaoUserClient kakaoUserClient(OAuthProperties properties) {
        return new KakaoUserClient(properties.kakao().userInfoUri());
    }

    @Bean
    public GoogleUserClient googleUserClient(OAuthProperties properties) {
        return new GoogleUserClient(properties.google().certsUri(), properties.google().clientId());
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(loginUserArgumentResolver);
    }
}
