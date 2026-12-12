package com.fitset.core.notification.listener;

import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.notification.facade.PushFacade;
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

    private final PushFacade pushFacade;

    @Async
    @TransactionalEventListener
    public void sendPushNotification(NotificationCreatedEvent event) {
        pushFacade.sendPushNotification(event.notification());
    }

    @EventListener
    public void deletePushTokens(UserLoggedOutEvent event) {
        pushFacade.deletePushTokens(event.userId());
    }

    @EventListener
    @Order(UserWithdrawnEvent.NOTIFICATION_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        pushFacade.deletePushTokens(event.userId());
    }
}
