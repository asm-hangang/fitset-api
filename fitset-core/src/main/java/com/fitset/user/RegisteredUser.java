package com.fitset.user;

/**
 * 조회하거나 새로 등록한 사용자와, 이번에 새로 등록됐는지 여부.
 */
public record RegisteredUser(
        User user,
        boolean isNew
) {
}
