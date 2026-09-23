package com.fitset.user.dto;

import com.fitset.user.domain.UserSetting;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateUserSettingRequest(
        @NotNull Boolean restEndNotificationEnabled,
        @NotNull Boolean socialNotificationEnabled,
        @NotNull @Min(0) @Max(600) Integer defaultRest,
        @NotNull Boolean workoutAutoShareEnabled
) {

    public void applyTo(UserSetting userSetting) {
        userSetting.apply(restEndNotificationEnabled, socialNotificationEnabled, defaultRest, workoutAutoShareEnabled);
    }
}
