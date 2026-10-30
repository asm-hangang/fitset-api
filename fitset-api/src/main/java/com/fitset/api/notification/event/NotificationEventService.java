package com.fitset.api.notification.event;

import com.fitset.core.domain.notification.Notification;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.feed.FeedLikedEvent;
import com.fitset.core.domain.social.follow.FollowedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationEventService {

    private final NotificationRepository notificationRepository;

    @EventListener
    @Transactional
    public void notifyCommentCreated(CommentCreatedEvent event) {
        Notification notification = Notification.comment(event.feed(), event.comment());

        saveUnlessSelfAction(notification);
    }

    @EventListener
    @Transactional
    public void notifyCommentLiked(CommentLikedEvent event) {
        Notification notification = Notification.commentLike(event.comment(), event.userId());

        saveUnlessSelfAction(notification);
    }

    @EventListener
    @Transactional
    public void notifyFeedLiked(FeedLikedEvent event) {
        Notification notification = Notification.feedLike(event.feed(), event.userId());

        saveUnlessSelfAction(notification);
    }

    @EventListener
    @Transactional
    public void notifyFollowed(FollowedEvent event) {
        Notification notification = Notification.follow(event.follow());

        notificationRepository.save(notification);
    }

    private void saveUnlessSelfAction(Notification notification) {
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }
}
