package com.fitset.global.infra.sqs;

import com.fitset.domain.social.feed.timeline.FeedTimelineService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

@RequiredArgsConstructor
@ConditionalOnExpression("'${fitset.feed-fan-out.queue-url:}' != ''")
public class FeedFanOutListener {

    private final FeedTimelineService feedTimelineService;

    @SqsListener("${fitset.feed-fan-out.queue-url}")
    public void receive(String feedId) {
        feedTimelineService.fanOut(UUID.fromString(feedId));
    }
}
