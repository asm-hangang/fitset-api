package com.fitset.core.notification.infra;

import com.fitset.global.infra.firebase.FirebaseProperties;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableConfigurationProperties(FirebaseProperties.class)
@Configuration(proxyBeanMethods = false)
public class FcmConfig {

    @Bean
    public FcmClient fcmClient(FirebaseProperties properties, MeterRegistry meterRegistry) throws IOException {
        if (StringUtils.isBlank(properties.serviceAccount())) {
            return new FcmClient(meterRegistry, null);
        }
        GoogleCredentials credentials = GoogleCredentials.fromStream(
                new ByteArrayInputStream(properties.serviceAccount().getBytes(StandardCharsets.UTF_8)));
        FirebaseApp app = FirebaseApp.initializeApp(
                FirebaseOptions.builder().setCredentials(credentials).build());
        return new FcmClient(meterRegistry, FirebaseMessaging.getInstance(app));
    }
}
