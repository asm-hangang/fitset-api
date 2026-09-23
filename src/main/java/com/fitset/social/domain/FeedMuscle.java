package com.fitset.social.domain;

import com.fitset._common.domain.BaseEntity;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "feed_muscle")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedMuscle extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feed_id", nullable = false)
    private Feed feed;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    FeedMuscle(Feed feed, Muscle muscle, MuscleRole role, int sortOrder) {
        this.feed = feed;
        this.muscleId = muscle.getId();
        this.name = muscle.getName();
        this.role = role;
        this.sortOrder = sortOrder;
    }
}
