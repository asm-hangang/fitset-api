package com.fitset.core.infra.jwt;

import com.fitset.core.infra.FitsetConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

@EnableConfigurationProperties(TokenProperties.class)
@Import({RsaKeyProvider.class, JwtProvider.class, RefreshTokenGenerator.class, JwtAuthenticationFilter.class})
public class JwtConfig implements FitsetConfig {
}
