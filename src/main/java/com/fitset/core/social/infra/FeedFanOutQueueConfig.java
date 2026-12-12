package com.fitset.core.social.infra;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@EnableConfigurationProperties(FeedFanOutQueueProperties.class)
@Import({FeedFanOutQueue.class, FeedFanOutListener.class, FeedFanOutDeadLetterQueue.class})
@Configuration(proxyBeanMethods = false)
public class FeedFanOutQueueConfig {}
