package com.fitset.fixture.notification;

import com.fitset.notification.domain.Notification;
import com.fitset.social.domain.Follow;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class NotificationPersister {

    private NotificationPersister() {}

    public static UUID persistFollowNotification(EntityManager em, UUID recipientId, UUID actorId) {
        Notification notification = Notification.follow(new Follow(actorId, recipientId));
        em.persist(notification);

        em.flush();
        em.clear();

        return notification.getId();
    }
}
