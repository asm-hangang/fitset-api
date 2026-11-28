package com.fitset.core.notification.service;


import com.fitset.core.notification.domain.Notification;
import com.fitset.core.notification.dto.NotificationListResponse;
import com.fitset.core.notification.dto.UnreadNotificationCountResponse;
import com.fitset.core.notification.event.NotificationCreatedEvent;
import com.fitset.core.notification.repository.NotificationRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedSummary;
import com.fitset.core.social.domain.Follow;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.service.FeedSummaryReader;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedRepository feedRepository;
    private final FeedSummaryReader feedSummaryReader;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, PageQuery pageQuery) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, pageQuery.toPageRequest());

        List<UUID> feedIds = notifications.getContent().stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Feed> feeds = feedRepository.findAllByIdIn(feedIds);
        List<FeedSummary> feedSummaries = feedSummaryReader.readAll(feeds);

        List<UUID> actorIds = notifications.getContent().stream().map(Notification::getActorId).distinct().toList();
        List<UserProfile> actors = userProfileRepository.findAllByUserIdIn(actorIds);

        List<UUID> commentIds = notifications.getContent().stream()
                .map(Notification::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<FeedComment> comments = feedCommentRepository.findAllByIdIn(commentIds);

        return NotificationListResponse.of(
                notifications,
                actors,
                feedSummaries,
                comments);
    }

    @Transactional(readOnly = true)
    public UnreadNotificationCountResponse getUnreadNotificationCount(UUID loginUserId) {
        long unreadCount = notificationRepository.countByRecipientIdAndReadAtIsNull(loginUserId);

        return new UnreadNotificationCountResponse(unreadCount);
    }

    @Transactional
    public void readNotification(UUID loginUserId, UUID notificationId) {
        Notification notification = notificationRepository.getById(notificationId);
        notification.verifyRecipient(loginUserId);

        notification.read(Instant.now());
    }

    @Transactional
    public void readAllNotifications(UUID loginUserId) {
        notificationRepository.readAllByRecipientId(loginUserId, Instant.now());
    }

    @Transactional
    public void notifyCommentCreated(Feed feed, FeedComment comment) {
        Notification notification = Notification.comment(feed, comment);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyCommentLiked(FeedComment comment, UUID likerId) {
        Notification notification = Notification.commentLike(comment, likerId);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyFeedLiked(Feed feed, UUID likerId) {
        Notification notification = Notification.feedLike(feed, likerId);

        saveUnlessSelfAction(notification);
    }

    @Transactional
    public void notifyFollowed(Follow follow) {
        Notification notification = Notification.follow(follow);

        save(notification);
    }

    @Transactional
    public void deleteFeedNotifications(UUID feedId) {
        notificationRepository.deleteAllByFeedId(feedId);
    }

    @Transactional
    public void deleteCommentNotifications(UUID commentId) {
        notificationRepository.deleteAllByCommentId(commentId);
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        notificationRepository.deleteAllInvolvingUser(userId);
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
