package com.fitset.domain.notification;

import com.fitset.domain.social.comment.CommentCreatedEvent;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.CommentLikedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationEventService {

    private final NotificationRepository notificationRepository;
    private final PushTokenRepository pushTokenRepository;
    private final ApplicationEventPublisher eventPublisher;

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

        save(notification);
    }

    @EventListener
    @Transactional
    public void deleteFeedNotifications(FeedDeletingEvent event) {
        notificationRepository.deleteAllByFeedId(event.feedId());
    }

    @EventListener
    @Transactional
    public void deleteCommentNotifications(CommentDeletingEvent event) {
        notificationRepository.deleteAllByCommentId(event.commentId());
    }

    @EventListener
    @Transactional
    public void deletePushTokens(UserLoggedOutEvent event) {
        pushTokenRepository.deleteAllByUserId(event.userId());
    }

    @EventListener
    @Order(UserWithdrawnEvent.NOTIFICATION_ORDER)
    @Transactional
    public void deleteAllOf(UserWithdrawnEvent event) {
        notificationRepository.deleteAllInvolvingUser(event.userId());
        pushTokenRepository.deleteAllByUserId(event.userId());
    }

    private void saveUnlessSelfAction(Notification notification) {
        if (!notification.isSelfAction()) {
            save(notification);
        }
    }

    private void save(Notification notification) {
        notificationRepository.save(notification);
        eventPublisher.publishEvent(new NotificationCreatedEvent(notification));
    }
}
