package com.fitset.core.social.listener;

import com.fitset.core.social.service.FeedService;
import com.fitset.global.event.FeedReportResolvedEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedRemovalEventListener {

    private final FeedService feedService;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        feedService.deleteAllOf(event.userId());
    }

    @EventListener
    public void deleteReportedFeed(FeedReportResolvedEvent event) {
        feedService.deleteReportedFeed(event.feedId());
    }
}
