package com.fitset.api.user.controller.dto;

import com.fitset.api.user.usecase.UpdateAvoidedMusclesUseCase;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record UpdateAvoidedMusclesRequest(
        @NotNull List<UUID> muscleIds
) {

    public UpdateAvoidedMusclesUseCase.Input toInput(UUID loginUserId) {
        return new UpdateAvoidedMusclesUseCase.Input(loginUserId, muscleIds);
    }
}
