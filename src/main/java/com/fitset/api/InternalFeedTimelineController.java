package com.fitset.api;

import com.fitset.domain.social.feed.timeline.FeedTimelineEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalFeedTimelineController {

    private final FeedTimelineEventService feedTimelineEventService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/internal/v1/feed-fan-out-relays")
    public void relayLeftFanOuts() {
        feedTimelineEventService.relayLeftFanOuts();
    }
}
