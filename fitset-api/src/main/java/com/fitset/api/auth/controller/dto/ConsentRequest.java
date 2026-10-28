package com.fitset.api.auth.controller.dto;

import com.fitset.api.auth.usecase.UpdateConsentsUseCase;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConsentRequest(
        @NotBlank String version,
        @NotNull Boolean ageOver14,
        @NotNull Boolean terms,
        @NotNull Boolean sensitiveHealth,
        @NotNull Boolean analytics
) {

    public UpdateConsentsUseCase.Input toInput(UUID loginUserId) {
        return new UpdateConsentsUseCase.Input(loginUserId, version, ageOver14, terms, sensitiveHealth, analytics);
    }
}
