package com.fitset.user.dto;

import com.fitset.user.domain.UserSetting;

public record UserSettingResponse(
        boolean restEndNotificationEnabled,
        boolean socialNotificationEnabled,
        int defaultRest,
        boolean workoutAutoShareEnabled
) {

    public static UserSettingResponse of(UserSetting userSetting) {
        return new UserSettingResponse(
                userSetting.isRestEndNotificationEnabled(),
                userSetting.isSocialNotificationEnabled(),
                userSetting.getDefaultRest(),
                userSetting.isWorkoutAutoShareEnabled());
    }
}
