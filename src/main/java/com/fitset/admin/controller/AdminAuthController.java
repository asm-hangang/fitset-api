package com.fitset.admin.controller;

import com.fitset._config.LoginAdmin;
import com.fitset.admin.dto.AdminLoginRequest;
import com.fitset.admin.dto.AdminResponse;
import com.fitset.admin.dto.AdminTokenResponse;
import com.fitset.auth.service.AdminAuthService;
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
    public AdminTokenResponse login(@Valid @RequestBody AdminLoginRequest request) {
        return adminAuthService.login(request);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/me")
    public AdminResponse getMe(@LoginAdmin UUID loginAdminId) {
        return adminAuthService.getAdmin(loginAdminId);
    }
}
