package com.fitset.listener;

import com.fitset.domain.notification.NotificationEventService;
import com.fitset.domain.social.comment.CommentCreatedEvent;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.CommentLikedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedLikedEvent;
import com.fitset.domain.social.follow.FollowedEvent;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationEventService notificationEventService;

    @EventListener
    public void notifyCommentCreated(CommentCreatedEvent event) {
        notificationEventService.notifyCommentCreated(event.feed(), event.comment());
    }

    @EventListener
    public void notifyCommentLiked(CommentLikedEvent event) {
        notificationEventService.notifyCommentLiked(event.comment(), event.userId());
    }

    @EventListener
    public void notifyFeedLiked(FeedLikedEvent event) {
        notificationEventService.notifyFeedLiked(event.feed(), event.userId());
    }

    @EventListener
    public void notifyFollowed(FollowedEvent event) {
        notificationEventService.notifyFollowed(event.follow());
    }

    @EventListener
    public void deleteFeedNotifications(FeedDeletingEvent event) {
        notificationEventService.deleteFeedNotifications(event.feedId());
    }

    @EventListener
    public void deleteCommentNotifications(CommentDeletingEvent event) {
        notificationEventService.deleteCommentNotifications(event.commentId());
    }

    @EventListener
    public void deletePushTokens(UserLoggedOutEvent event) {
        notificationEventService.deletePushTokens(event.userId());
    }

    @EventListener
    @Order(UserWithdrawnEvent.NOTIFICATION_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        notificationEventService.deleteAllOf(event.userId());
    }
}
