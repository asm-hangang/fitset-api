package com.fitset.admin.auth.controller;

import com.fitset.admin.auth.dto.AdminLoginRequest;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.admin.auth.service.AdminAuthService;
import com.fitset.global.security.web.LoginAdmin;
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

    private final AdminAuthService adminAuthService;

    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/api/v1/admin/auth/login")
    public AdminLoginResponse login(@Valid @RequestBody AdminLoginRequest request) {
        return adminAuthService.login(request);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/me")
    public AdminMeResponse getMe(@LoginAdmin UUID loginAdminId) {
        return adminAuthService.getMe(loginAdminId);
    }
}
