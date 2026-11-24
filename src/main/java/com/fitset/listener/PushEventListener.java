package com.fitset.listener;

import com.fitset.domain.notification.NotificationCreatedEvent;
import com.fitset.domain.notification.PushService;
import lombok.RequiredArgsConstructor;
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
}
