package com.fitset.admin.auth.controller.dto;

import com.fitset.admin.auth.usecase.AdminLoginUseCase;
import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(
        @NotBlank String loginId,
        @NotBlank String password
) {

    public AdminLoginUseCase.Input toInput() {
        return new AdminLoginUseCase.Input(loginId, password);
    }
}
