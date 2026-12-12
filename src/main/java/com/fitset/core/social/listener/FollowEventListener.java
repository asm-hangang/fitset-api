package com.fitset.core.social.listener;

import com.fitset.core.social.service.FollowService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FollowEventListener {

    private final FollowService followService;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        followService.deleteAllOf(event.userId());
    }
}
