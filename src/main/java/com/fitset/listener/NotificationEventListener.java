package com.fitset.listener;

import com.fitset.domain.notification.NotificationService;
import com.fitset.domain.social.comment.CommentCreatedEvent;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.CommentLikedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.follow.FollowedEvent;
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
