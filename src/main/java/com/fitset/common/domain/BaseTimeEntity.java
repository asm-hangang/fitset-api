package com.fitset.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * 모든 엔티티가 공유하는 생성·수정 시각.
 *
 * <p>Spring Data JPA Auditing 대신 Hibernate 타임스탬프를 쓴다. 감사 주체(누가 바꿨는지)가 필요 없어
 * {@code @EnableJpaAuditing} + 엔티티 리스너를 들일 이유가 없다. 필요해지면 그때 전환한다.
 */
@MappedSuperclass
@Getter
public abstract class BaseTimeEntity {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
