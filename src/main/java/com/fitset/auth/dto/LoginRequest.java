package com.fitset.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 소셜 로그인 요청. provider는 kakao·google만 허용하며, 개인정보 필수 동의가 없으면 로그인이 거부된다.
 */
public record LoginRequest(
        @NotBlank String provider,
        @NotBlank String providerToken,
        @NotNull Boolean agreedToPrivacyPolicy) {
}
