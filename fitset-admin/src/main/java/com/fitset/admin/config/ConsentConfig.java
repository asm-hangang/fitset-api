package com.fitset.admin.config;

import com.fitset.core.infra.consent.ConsentProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ConsentProperties.class)
public class ConsentConfig {
}
