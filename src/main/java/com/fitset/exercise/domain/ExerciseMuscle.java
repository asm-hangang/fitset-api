package com.fitset.exercise.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

/**
 * 종목-근육 연결. 역할(주요/보조)을 함께 가진다.
 */
@Entity
@Table(name = "exercise_muscle")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExerciseMuscle {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "muscle_id", nullable = false)
    private Muscle muscle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    private ExerciseMuscle(Exercise exercise, Muscle muscle, MuscleRole role) {
        this.exercise = exercise;
        this.muscle = muscle;
        this.role = role;
    }

    static ExerciseMuscle of(Exercise exercise, Muscle muscle, MuscleRole role) {
        return new ExerciseMuscle(exercise, muscle, role);
    }
}
