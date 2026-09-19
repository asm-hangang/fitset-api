package com.fitset.auth.controller;

import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;

@Tag(name = "인증", description = "소셜 로그인·토큰 재발급·로그아웃 API")
public interface AuthApi {

    @Operation(
            summary = "소셜 로그인/가입",
            description = "소셜 공급자 토큰을 검증해 로그인하고, 최초면 가입 후 앱 JWT 를 발급한다. 최초 가입 여부는 응답의 isNewUser 가 말한다.")
    LoginResponse login(LoginRequest request);

    @Operation(summary = "액세스 토큰 재발급", description = "유효한 refresh 토큰으로 새 access 토큰을 발급한다(refresh 회전).")
    TokenResponse refresh(TokenRefreshRequest request);

    @Operation(summary = "로그아웃", description = "현재 사용자의 refresh 토큰을 무효화한다.")
    void logout(UUID loginUserId);
}
