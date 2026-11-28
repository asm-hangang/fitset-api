package com.fitset.core.social.infra;

import static java.util.Objects.requireNonNull;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FeedFanOutQueue {

    private final SqsTemplate sqsTemplate;
    private final FeedFanOutQueueProperties properties;

    public boolean isEnabled() {
        String queueUrl = properties.queueUrl();
        return queueUrl != null && !queueUrl.isBlank();
    }

    public void send(UUID feedId) {
        sqsTemplate.send(requireNonNull(properties.queueUrl()), feedId.toString());
    }
}
