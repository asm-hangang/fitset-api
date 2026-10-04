package com.fitset.user.domain;

import com.fitset._common.domain.BaseEntity;
import com.fitset.notification.domain.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_setting")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserSetting extends BaseEntity {

    private static final int DEFAULT_REST = 90;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "rest_end_notification_enabled", nullable = false)
    private boolean restEndNotificationEnabled;

    @Column(name = "like_notification_enabled", nullable = false)
    private boolean likeNotificationEnabled;

    @Column(name = "comment_notification_enabled", nullable = false)
    private boolean commentNotificationEnabled;

    @Column(name = "follow_notification_enabled", nullable = false)
    private boolean followNotificationEnabled;

    @Column(name = "default_rest", nullable = false)
    private int defaultRest;

    @Column(name = "workout_auto_share_enabled", nullable = false)
    private boolean workoutAutoShareEnabled;

    private UserSetting(UUID userId) {
        this.userId = userId;
        apply(true, true, true, true, DEFAULT_REST, false);
    }

    public static UserSetting defaultOf(UUID userId) {
        return new UserSetting(userId);
    }

    public void apply(
            boolean restEndNotificationEnabled,
            boolean likeNotificationEnabled,
            boolean commentNotificationEnabled,
            boolean followNotificationEnabled,
            int defaultRest,
            boolean workoutAutoShareEnabled
    ) {
        this.restEndNotificationEnabled = restEndNotificationEnabled;
        this.likeNotificationEnabled = likeNotificationEnabled;
        this.commentNotificationEnabled = commentNotificationEnabled;
        this.followNotificationEnabled = followNotificationEnabled;
        this.defaultRest = defaultRest;
        this.workoutAutoShareEnabled = workoutAutoShareEnabled;
    }

    public boolean allowsPush(NotificationType type) {
        return switch (type) {
            case FEED_LIKE, COMMENT_LIKE -> likeNotificationEnabled;
            case COMMENT -> commentNotificationEnabled;
            case FOLLOW -> followNotificationEnabled;
        };
    }
}
