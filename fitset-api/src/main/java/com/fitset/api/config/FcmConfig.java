package com.fitset.api.config;

import com.fitset.api.notification.client.FcmClient;
import com.fitset.api.notification.client.FirebaseProperties;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(FirebaseProperties.class)
public class FcmConfig {

    @Bean
    public FcmClient fcmClient(FirebaseProperties properties) throws IOException {
        if (StringUtils.isBlank(properties.serviceAccount())) {
            return new FcmClient(null);
        }
        GoogleCredentials credentials = GoogleCredentials.fromStream(
                new ByteArrayInputStream(properties.serviceAccount().getBytes(StandardCharsets.UTF_8)));
        FirebaseApp app = FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(credentials).build());
        return new FcmClient(FirebaseMessaging.getInstance(app));
    }
}
