package com.fitset.global.infra.analytics;

import com.fitset.global.infra.client.ClientLoggingInterceptor;
import com.fitset.global.infra.firebase.FirebaseProperties;
import com.google.auth.oauth2.GoogleCredentials;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@EnableConfigurationProperties({AnalyticsProperties.class, FirebaseProperties.class})
@Configuration(proxyBeanMethods = false)
public class AnalyticsClientConfig {

    private static final String BIGQUERY_BASE_URL = "https://bigquery.googleapis.com/bigquery/v2";
    private static final String BIGQUERY_READONLY_SCOPE = "https://www.googleapis.com/auth/bigquery.readonly";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(25);

    @Bean
    public AppAnalyticsClient appAnalyticsClient(AnalyticsProperties properties, FirebaseProperties firebaseProperties)
            throws IOException {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        RestClient restClient = RestClient.builder()
                .baseUrl(BIGQUERY_BASE_URL)
                .requestFactory(factory)
                .requestInterceptor(new ClientLoggingInterceptor())
                .build();
        return new AppAnalyticsClient(restClient, credentialsOf(firebaseProperties.serviceAccount()), properties);
    }

    private static @Nullable GoogleCredentials credentialsOf(String serviceAccount) throws IOException {
        if (StringUtils.isBlank(serviceAccount)) {
            return null;
        }
        return GoogleCredentials.fromStream(new ByteArrayInputStream(serviceAccount.getBytes(StandardCharsets.UTF_8)))
                .createScoped(List.of(BIGQUERY_READONLY_SCOPE));
    }
}
