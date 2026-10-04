package com.fitset.user.dto;

import com.fitset.user.domain.UserSetting;

public record UserSettingResponse(
        boolean restEndNotificationEnabled,
        boolean likeNotificationEnabled,
        boolean commentNotificationEnabled,
        boolean followNotificationEnabled,
        int defaultRest,
        boolean workoutAutoShareEnabled
) {

    public static UserSettingResponse of(UserSetting userSetting) {
        return new UserSettingResponse(
                userSetting.isRestEndNotificationEnabled(),
                userSetting.isLikeNotificationEnabled(),
                userSetting.isCommentNotificationEnabled(),
                userSetting.isFollowNotificationEnabled(),
                userSetting.getDefaultRest(),
                userSetting.isWorkoutAutoShareEnabled());
    }
}
