package com.fitset.listener;

import com.fitset.domain.user.profile.ProfileEventService;
import com.fitset.domain.user.profile.ProfileService;
import com.fitset.domain.user.profile.UserProfileCreatedEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ProfileEventListener {

    private final ProfileEventService profileEventService;
    private final ProfileService profileService;

    @EventListener
    @Order(UserWithdrawnEvent.USER_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        profileEventService.deleteAllOf(event.userId());
    }

    @TransactionalEventListener
    public void notifySignedUp(UserProfileCreatedEvent event) {
        profileService.notifySignedUp(event.nickname());
    }
}
