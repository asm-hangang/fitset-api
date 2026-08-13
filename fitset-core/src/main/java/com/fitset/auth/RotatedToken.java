package com.fitset.auth;

import java.util.UUID;

/**
 * 회전된 refresh 토큰과 그 소유자. 회전은 저장된 토큰을 확인해야 하므로 소유자를 함께 알려준다.
 */
public record RotatedToken(UUID userId, String tokenValue) {
}
