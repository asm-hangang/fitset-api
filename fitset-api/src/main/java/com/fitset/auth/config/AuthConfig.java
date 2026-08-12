package com.fitset.auth.config;

import com.fitset.auth.token.RefreshTokenGenerator;
import com.fitset.auth.token.RefreshTokenProperties;
import com.fitset.auth.web.LoginUserArgumentResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(RefreshTokenProperties.class)
@RequiredArgsConstructor
public class AuthConfig implements WebMvcConfigurer {

    private final LoginUserArgumentResolver loginUserArgumentResolver;

    // core 는 스프링을 모르므로 조립은 실행 모듈이 맡는다.
    // 구현 모듈(support-jwt·client-oauth)의 빈은 각 모듈이 스스로 등록한다.
    @Bean
    public RefreshTokenGenerator refreshTokenGenerator(RefreshTokenProperties properties) {
        return new RefreshTokenGenerator(properties.refreshTokenTtl());
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(loginUserArgumentResolver);
    }
}
