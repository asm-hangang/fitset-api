package com.fitset.core.notification.listener;

import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.notification.service.PushNotificationService;
import com.fitset.core.notification.service.PushService;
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
    private final PushNotificationService pushNotificationService;

    @Async
    @TransactionalEventListener
    public void sendPushNotification(NotificationCreatedEvent event) {
        pushNotificationService.sendPushNotification(event.notification());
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
