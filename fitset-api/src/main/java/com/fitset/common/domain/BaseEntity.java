package com.fitset.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * 모든 엔티티가 공유하는 식별자와 생성·수정 시각.
 *
 * <p>식별자는 시간순으로 증가하는 UUID v7이다. 랜덤 UUID는 삽입 위치가 흩어져 PK 인덱스가 단편화되므로,
 * 정렬 가능한 UUID로 삽입 지역성을 확보한다.
 *
 * <p>시각은 Spring Data JPA Auditing 대신 Hibernate 타임스탬프로 채운다. 감사 주체(누가 바꿨는지)가
 * 필요 없어 {@code @EnableJpaAuditing} + 엔티티 리스너를 들일 이유가 없다. 필요해지면 그때 전환한다.
 */
@MappedSuperclass
@Getter
public abstract class BaseEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
