package com.fitset.core.domain.notification;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.follow.Follow;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.DomainEvents;

@Entity
@Table(name = "notification")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(name = "recipient_id", nullable = false)
    private UUID recipientId;

    @Column(name = "actor_id", nullable = false)
    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(name = "feed_id")
    private @Nullable UUID feedId;

    @Column(name = "comment_id")
    private @Nullable UUID commentId;

    @Column(name = "read_at")
    private @Nullable Instant readAt;

    private Notification(UUID recipientId, UUID actorId, NotificationType type, @Nullable UUID feedId, @Nullable UUID commentId) {
        this.recipientId = recipientId;
        this.actorId = actorId;
        this.type = type;
        this.feedId = feedId;
        this.commentId = commentId;
    }

    public static Notification feedLike(Feed feed, UUID actorId) {
        return new Notification(feed.getUserId(), actorId, NotificationType.FEED_LIKE, feed.getId(), null);
    }

    public static Notification comment(Feed feed, FeedComment comment) {
        return new Notification(
                feed.getUserId(), comment.getUserId(), NotificationType.COMMENT, feed.getId(), comment.getId());
    }

    public static Notification commentLike(FeedComment comment, UUID actorId) {
        return new Notification(
                comment.getUserId(), actorId, NotificationType.COMMENT_LIKE, comment.getFeedId(), comment.getId());
    }

    public static Notification follow(Follow follow) {
        return new Notification(follow.getFolloweeId(), follow.getFollowerId(), NotificationType.FOLLOW, null, null);
    }

    @DomainEvents
    public List<Notification> domainEvents() {
        return List.of(this);
    }

    public boolean isSelfAction() {
        return recipientId.equals(actorId);
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void verifyRecipient(UUID userId) {
        if (!recipientId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.NOTIFICATION_FORBIDDEN);
        }
    }

    public void read(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }
}
