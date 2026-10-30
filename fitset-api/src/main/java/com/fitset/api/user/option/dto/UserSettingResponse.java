package com.fitset.api.user.option.dto;

import com.fitset.core.domain.user.option.UserSetting;

public record UserSettingResponse(
        boolean restEndNotificationEnabled,
        boolean likeNotificationEnabled,
        boolean commentNotificationEnabled,
        boolean followNotificationEnabled,
        int defaultRest
) {

    public static UserSettingResponse from(UserSetting userSetting) {
        return new UserSettingResponse(
                userSetting.isRestEndNotificationEnabled(),
                userSetting.isLikeNotificationEnabled(),
                userSetting.isCommentNotificationEnabled(),
                userSetting.isFollowNotificationEnabled(),
                userSetting.getDefaultRest());
    }
}
