package com.fitset.core.user.dto;

import com.fitset.core.user.domain.UserSetting;
import jakarta.validation.constraints.NotNull;

public record UpdateUserSettingRequest(
        @NotNull Boolean restEndNotificationEnabled,
        @NotNull Boolean likeNotificationEnabled,
        @NotNull Boolean commentNotificationEnabled,
        @NotNull Boolean followNotificationEnabled,
        @NotNull Integer defaultRest) {
    public void applyTo(UserSetting userSetting) {
        userSetting.updatePreferences(
                restEndNotificationEnabled,
                likeNotificationEnabled,
                commentNotificationEnabled,
                followNotificationEnabled,
                defaultRest);
    }
}
