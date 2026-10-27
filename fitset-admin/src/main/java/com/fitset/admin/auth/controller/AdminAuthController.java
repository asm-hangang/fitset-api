package com.fitset.admin.auth.controller;

import com.fitset.admin.auth.controller.dto.AdminLoginRequest;
import com.fitset.admin.auth.usecase.AdminGetMeUseCase;
import com.fitset.admin.auth.usecase.AdminLoginUseCase;
import com.fitset.admin.config.LoginAdmin;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminLoginUseCase adminLoginUseCase;
    private final AdminGetMeUseCase adminGetMeUseCase;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/admin/auth/login")
    public AdminLoginUseCase.Output login(@Valid @RequestBody AdminLoginRequest request) {
        return adminLoginUseCase.execute(request.toInput());
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/me")
    public AdminGetMeUseCase.Output getMe(@LoginAdmin UUID loginAdminId) {
        return adminGetMeUseCase.execute(new AdminGetMeUseCase.Input(loginAdminId));
    }
}
