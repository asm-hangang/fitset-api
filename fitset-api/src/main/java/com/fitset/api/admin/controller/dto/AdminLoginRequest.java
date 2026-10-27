package com.fitset.api.admin.controller.dto;

import com.fitset.api.auth.usecase.AdminLoginUseCase;
import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(
        @NotBlank String loginId,
        @NotBlank String password
) {

    public AdminLoginUseCase.Input toInput() {
        return new AdminLoginUseCase.Input(loginId, password);
    }
}
