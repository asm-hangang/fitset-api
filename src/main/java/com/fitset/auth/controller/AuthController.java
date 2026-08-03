package com.fitset.auth.controller;

import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.service.AuthService;
import com.fitset.auth.web.LoginUser;
import com.fitset.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증", description = "소셜 로그인·토큰 재발급·로그아웃 API")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "소셜 로그인/가입", description = "소셜 공급자 토큰을 검증해 로그인하고, 최초면 가입 후 앱 JWT를 발급한다.")
    @PostMapping(path = "/login", version = "1")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        HttpStatus status = response.isNewUser() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ApiResponse.ok(response));
    }

    @Operation(summary = "액세스 토큰 재발급", description = "유효한 refresh 토큰으로 새 access 토큰을 발급한다(refresh 회전).")
    @PostMapping(path = "/token/refresh", version = "1")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.refresh(request)));
    }

    @Operation(summary = "로그아웃", description = "현재 사용자의 refresh 토큰을 무효화한다.")
    @PostMapping(path = "/logout", version = "1")
    public ResponseEntity<Void> logout(@LoginUser UUID userId) {
        authService.logout(userId);
        return ResponseEntity.noContent().build();
    }
}
