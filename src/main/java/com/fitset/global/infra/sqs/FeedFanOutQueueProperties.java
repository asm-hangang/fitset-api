package com.fitset.global.infra.sqs;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.feed-fan-out")
public record FeedFanOutQueueProperties(@Nullable String queueUrl) {
}
