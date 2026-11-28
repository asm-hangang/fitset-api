package com.fitset.core.auth.infra;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Profile("dev")
@Configuration
@EnableConfigurationProperties(TestLoginProperties.class)
public class TestLoginConfig {}
