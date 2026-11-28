package com.fitset.core.user.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserSettingRequest(
        @NotNull Boolean restEndNotificationEnabled,
        @NotNull Boolean likeNotificationEnabled,
        @NotNull Boolean commentNotificationEnabled,
        @NotNull Boolean followNotificationEnabled,
        @NotNull Integer defaultRest
) {
}
