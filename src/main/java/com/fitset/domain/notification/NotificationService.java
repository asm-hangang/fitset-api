package com.fitset.domain.notification;

import com.fitset.api.dto.NotificationListResponse;
import com.fitset.api.dto.UnreadNotificationCountResponse;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedSummary;
import com.fitset.domain.social.feed.service.FeedSummaryReader;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedSummaryReader feedSummaryReader;

    @Transactional(readOnly = true)
    public NotificationListResponse getNotifications(UUID loginUserId, PageQuery pageQuery) {
        Slice<Notification> notifications = notificationRepository.findAllByRecipientIdOrderByCreatedAtDescIdDesc(
                loginUserId, pageQuery.toPageRequest());

        List<UUID> feedIds = notifications.getContent().stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<FeedSummary> feeds = feedSummaryReader.read(feedIds);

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
                feeds,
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
}
