package com.fitset.global.security.token;

import com.fitset.global.security.web.JwtAuthenticationFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@EnableConfigurationProperties(TokenProperties.class)
@Import({RsaKeyProvider.class, JwtProvider.class, RefreshTokenGenerator.class, JwtAuthenticationFilter.class})
@Configuration(proxyBeanMethods = false)
public class JwtConfig {}
