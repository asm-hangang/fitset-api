package com.fitset.auth.domain;

/**
 * 소셜 공급자 토큰 검증 결과로 얻은 사용자 정보.
 */
public record SocialUser(String providerUserId, String email) {
}
