package com.fitset.user.dto;

import java.util.UUID;

/**
 * 도메인 경계를 넘는 사용자 식별 결과. {@code auth} 등 타 도메인은 엔티티가 아닌 이 DTO로만 사용자를 참조한다.
 * {@code isNewUser}는 이번 {@code findOrCreate} 호출로 신규 가입되었는지를 나타낸다.
 */
public record UserSummary(UUID id, String provider, String email, boolean isNewUser) {
}
