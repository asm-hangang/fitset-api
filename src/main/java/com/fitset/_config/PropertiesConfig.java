package com.fitset._config;

import com.fitset._common.notifier.SlackProperties;
import com.fitset.auth.client.OAuthProperties;
import com.fitset.auth.jwt.TokenProperties;
import com.fitset.exercise.domain.MediaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        TokenProperties.class,
        OAuthProperties.class,
        SlackProperties.class,
        MediaProperties.class
})
public class PropertiesConfig {
}
