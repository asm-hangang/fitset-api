package com.fitset.api.auth.controller.dto;

import com.fitset.api.auth.usecase.input.ConsentInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ConsentRequest(
        @NotBlank String version,
        @NotNull Boolean ageOver14,
        @NotNull Boolean terms,
        @NotNull Boolean sensitiveHealth,
        @NotNull Boolean analytics
) {

    public ConsentInput toInput() {
        return new ConsentInput(version, ageOver14, terms, sensitiveHealth, analytics);
    }
}
