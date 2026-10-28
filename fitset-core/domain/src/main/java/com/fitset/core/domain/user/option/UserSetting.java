package com.fitset.core.domain.user.option;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.notification.NotificationType;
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
    private static final int MAX_DEFAULT_REST = 600;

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

    private UserSetting(UUID userId) {
        this.userId = userId;
        apply(true, true, true, true, DEFAULT_REST);
    }

    public static UserSetting defaultOf(UUID userId) {
        return new UserSetting(userId);
    }

    public void apply(
            boolean restEndNotificationEnabled,
            boolean likeNotificationEnabled,
            boolean commentNotificationEnabled,
            boolean followNotificationEnabled,
            int defaultRest
    ) {
        verifyDefaultRest(defaultRest);
        this.restEndNotificationEnabled = restEndNotificationEnabled;
        this.likeNotificationEnabled = likeNotificationEnabled;
        this.commentNotificationEnabled = commentNotificationEnabled;
        this.followNotificationEnabled = followNotificationEnabled;
        this.defaultRest = defaultRest;
    }

    private static void verifyDefaultRest(int defaultRest) {
        if (defaultRest < 0 || defaultRest > MAX_DEFAULT_REST) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public boolean allowsPush(NotificationType type) {
        return switch (type) {
            case FEED_LIKE, COMMENT_LIKE -> likeNotificationEnabled;
            case COMMENT -> commentNotificationEnabled;
            case FOLLOW -> followNotificationEnabled;
        };
    }
}
