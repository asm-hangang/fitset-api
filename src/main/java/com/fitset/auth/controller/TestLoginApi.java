package com.fitset.auth.controller;

import com.fitset.auth.dto.TokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "테스트 로그인", description = "dev 전용 — 테스트 계정으로 로그인하는 API")
public interface TestLoginApi {

    @Operation(
            summary = "테스트 계정 로그인",
            description = "dev 테스트 계정(fitset.test-login.provider-user-id)으로 앱 JWT 를 발급한다. dev 프로필에서만 존재한다.")
    TokenResponse login();
}
