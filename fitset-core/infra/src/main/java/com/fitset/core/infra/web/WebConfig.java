package com.fitset.core.infra.web;

import com.fitset.core.infra.FitsetConfig;
import com.fitset.core.infra.slack.SlackClientConfig;
import org.springframework.context.annotation.Import;

@Import({GlobalExceptionHandler.class, RequestLoggingFilter.class, SlackClientConfig.class})
public class WebConfig implements FitsetConfig {
}
