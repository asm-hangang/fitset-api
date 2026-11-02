package com.fitset.global.infra.oauth;

import com.fitset.global.infra.client.ClientLoggingInterceptor;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@EnableConfigurationProperties(OAuthProperties.class)
@Import({
        KakaoTokenVerifier.class,
        GoogleTokenVerifier.class,
        AppleTokenVerifier.class,
        SocialIdentityVerifier.class,
        AppleTokenClient.class,
        KakaoUnlinkClient.class,
})
@Configuration(proxyBeanMethods = false)
public class OAuthClientConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

    @Bean
    public RestClient oauthRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder()
                .requestFactory(factory)
                .requestInterceptor(new ClientLoggingInterceptor())
                .build();
    }
}
