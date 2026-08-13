package com.fitset.auth;

import com.fitset.user.User;

/**
 * 소셜 검증을 통과한 사용자와, 이번 로그인에서 새로 가입했는지 여부.
 */
public record AuthenticatedUser(User user, boolean isNewUser) {
}
