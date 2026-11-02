package com.fitset.global.infra.sqs;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@EnableConfigurationProperties(FeedFanOutQueueProperties.class)
@Import({FeedFanOutQueue.class, FeedFanOutListener.class})
@Configuration(proxyBeanMethods = false)
public class FeedFanOutQueueConfig {
}
