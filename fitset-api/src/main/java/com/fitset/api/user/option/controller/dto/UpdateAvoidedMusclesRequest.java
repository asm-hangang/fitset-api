package com.fitset.api.user.option.controller.dto;

import com.fitset.api.user.option.UpdateAvoidedMusclesUseCase;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record UpdateAvoidedMusclesRequest(
        @NotNull List<@NotNull UUID> muscleIds
) {

    public UpdateAvoidedMusclesUseCase.Input toInput(UUID loginUserId) {
        return new UpdateAvoidedMusclesUseCase.Input(loginUserId, muscleIds);
    }
}
