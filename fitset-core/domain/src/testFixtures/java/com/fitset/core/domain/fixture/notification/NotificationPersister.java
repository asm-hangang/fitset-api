package com.fitset.core.domain.fixture.notification;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.follow.Follow;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class NotificationPersister {

    private NotificationPersister() {}

    public static UUID persistFeedLikeNotification(EntityManager em, UUID feedId, UUID actorId) {
        Notification notification = Notification.feedLike(em.find(Feed.class, feedId), actorId);
        em.persist(notification);
        em.flush();
        em.clear();
        return notification.getId();
    }

    public static UUID persistFollowNotification(EntityManager em, UUID recipientId, UUID actorId) {
        Notification notification = Notification.follow(new Follow(actorId, recipientId));
        em.persist(notification);

        em.flush();
        em.clear();

        return notification.getId();
    }
}
