package com.fitset.core.social.infra;

import com.fitset.core.social.service.FeedFanOutService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

@RequiredArgsConstructor
@ConditionalOnExpression("'${fitset.feed-fan-out.queue-url:}' != ''")
public class FeedFanOutListener {

    private final FeedFanOutService feedFanOutService;

    @SqsListener("${fitset.feed-fan-out.queue-url}")
    public void receive(String feedId) {
        feedFanOutService.fanOut(UUID.fromString(feedId));
    }
}
