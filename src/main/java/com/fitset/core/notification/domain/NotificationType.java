package com.fitset.core.notification.domain;

import com.fitset.core.user.domain.UserSetting;

public enum NotificationType {
    FEED_LIKE,
    COMMENT,
    COMMENT_LIKE,
    FOLLOW;

    public boolean isAllowedBy(UserSetting setting) {
        return switch (this) {
            case FEED_LIKE, COMMENT_LIKE -> setting.isLikeNotificationEnabled();
            case COMMENT -> setting.isCommentNotificationEnabled();
            case FOLLOW -> setting.isFollowNotificationEnabled();
        };
    }
}
