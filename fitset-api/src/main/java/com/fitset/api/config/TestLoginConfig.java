package com.fitset.api.config;

import com.fitset.core.domain.auth.TestLoginProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Profile("dev")
@Configuration
@EnableConfigurationProperties(TestLoginProperties.class)
public class TestLoginConfig {
}
