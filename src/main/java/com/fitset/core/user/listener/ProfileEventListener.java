package com.fitset.core.user.listener;

import com.fitset.core.user.event.UserProfileCreatedEvent;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ProfileEventListener {

    private final ProfileService profileService;

    @EventListener
    @Order(UserWithdrawnEvent.USER_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        profileService.deleteAllOf(event.userId());
    }

    @TransactionalEventListener
    public void notifySignedUp(UserProfileCreatedEvent event) {
        profileService.notifySignedUp(event.nickname());
    }
}
