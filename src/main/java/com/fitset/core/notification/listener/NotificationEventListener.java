package com.fitset.core.notification.listener;

import com.fitset.core.notification.service.NotificationService;
import com.fitset.core.social.event.CommentCreatedEvent;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.CommentLikedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedLikedEvent;
import com.fitset.core.social.event.FollowedEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @EventListener
    public void notifyCommentCreated(CommentCreatedEvent event) {
        notificationService.notifyCommentCreated(event.feed(), event.comment());
    }

    @EventListener
    public void notifyCommentLiked(CommentLikedEvent event) {
        notificationService.notifyCommentLiked(event.comment(), event.userId());
    }

    @EventListener
    public void notifyFeedLiked(FeedLikedEvent event) {
        notificationService.notifyFeedLiked(event.feed(), event.userId());
    }

    @EventListener
    public void notifyFollowed(FollowedEvent event) {
        notificationService.notifyFollowed(event.follow());
    }

    @EventListener
    public void deleteFeedNotifications(FeedDeletingEvent event) {
        notificationService.deleteFeedNotifications(event.feedId());
    }

    @EventListener
    public void deleteCommentNotifications(CommentDeletingEvent event) {
        notificationService.deleteCommentNotifications(event.commentId());
    }

    @EventListener
    @Order(UserWithdrawnEvent.NOTIFICATION_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        notificationService.deleteAllOf(event.userId());
    }
}
