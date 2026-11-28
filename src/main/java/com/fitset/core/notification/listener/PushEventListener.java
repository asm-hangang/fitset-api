package com.fitset.listener;

import com.fitset.domain.notification.NotificationCreatedEvent;
import com.fitset.domain.notification.push.PushService;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class PushEventListener {

    private final PushService pushService;

    @Async
    @TransactionalEventListener
    public void sendPushNotification(NotificationCreatedEvent event) {
        pushService.sendPushNotification(event.notification());
    }

    @EventListener
    public void deletePushTokens(UserLoggedOutEvent event) {
        pushService.deletePushTokens(event.userId());
    }

    @EventListener
    @Order(UserWithdrawnEvent.NOTIFICATION_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        pushService.deletePushTokens(event.userId());
    }
}
