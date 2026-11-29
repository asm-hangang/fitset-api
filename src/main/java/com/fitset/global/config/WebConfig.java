package com.fitset.global.config;

import com.fitset.global.exception.handler.GlobalExceptionHandler;
import com.fitset.global.infra.slack.SlackClientConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Import({GlobalExceptionHandler.class, RequestLoggingFilter.class, SlackClientConfig.class})
@Configuration(proxyBeanMethods = false)
public class WebConfig {}
