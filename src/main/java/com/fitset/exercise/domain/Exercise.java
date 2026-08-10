package com.fitset.exercise.domain;

import com.fitset.common.domain.BaseTimeEntity;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exercise")
@BatchSize(size = 100)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exercise extends BaseTimeEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExerciseType exerciseType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<Instruction> instructions = new ArrayList<>();

    @OneToMany(mappedBy = "exercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ExerciseMuscle> exerciseMuscles = new ArrayList<>();

    private Exercise(
            String name,
            String slug,
            Difficulty difficulty,
            ExerciseType exerciseType,
            Equipment equipment,
            List<Instruction> instructions) {
        this.name = name;
        this.slug = slug;
        this.difficulty = difficulty;
        this.exerciseType = exerciseType;
        this.equipment = equipment;
        this.instructions = new ArrayList<>(instructions);
    }

    public static Exercise create(
            String name,
            String slug,
            Difficulty difficulty,
            ExerciseType exerciseType,
            Equipment equipment,
            List<Instruction> instructions) {
        if (name == null || name.isBlank()
                || slug == null || slug.isBlank()
                || difficulty == null
                || exerciseType == null
                || equipment == null
                || instructions == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new Exercise(name, slug, difficulty, exerciseType, equipment, instructions);
    }

    public List<Muscle> musclesOf(MuscleRole role) {
        return exerciseMuscles.stream()
                .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                .map(ExerciseMuscle::getMuscle)
                .toList();
    }
}
