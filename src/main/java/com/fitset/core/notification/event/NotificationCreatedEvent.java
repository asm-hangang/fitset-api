package com.fitset.core.notification.event;

import com.fitset.core.notification.domain.Notification;

public record NotificationCreatedEvent(
        Notification notification
) {
}
