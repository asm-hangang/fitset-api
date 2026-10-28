package com.fitset.api.user.option.controller.dto;

import com.fitset.api.user.option.UpdateSettingUseCase;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UpdateUserSettingRequest(
        @NotNull Boolean restEndNotificationEnabled,
        @NotNull Boolean likeNotificationEnabled,
        @NotNull Boolean commentNotificationEnabled,
        @NotNull Boolean followNotificationEnabled,
        @NotNull Integer defaultRest
) {

    public UpdateSettingUseCase.Input toInput(UUID loginUserId) {
        return new UpdateSettingUseCase.Input(loginUserId, restEndNotificationEnabled, likeNotificationEnabled,
                commentNotificationEnabled, followNotificationEnabled, defaultRest);
    }
}
