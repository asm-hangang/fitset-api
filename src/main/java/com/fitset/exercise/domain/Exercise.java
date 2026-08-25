package com.fitset.exercise.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.common.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exercise")
@BatchSize(size = 100)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exercise extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String thumbnailKey;

    @Column(nullable = false)
    private String videoKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExerciseType exerciseType;

    @Column(name = "equipment_id", nullable = false)
    private UUID equipmentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<Instruction> instructions = new ArrayList<>();

    @OneToMany(mappedBy = "exercise", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ExerciseMuscle> exerciseMuscles = new ArrayList<>();

    private Exercise(
            String name,
            String thumbnailKey,
            String videoKey,
            Difficulty difficulty,
            ExerciseType exerciseType,
            UUID equipmentId,
            List<Instruction> instructions
    ) {
        this.name = requireNonNull(name);
        this.thumbnailKey = requireNonNull(thumbnailKey);
        this.videoKey = requireNonNull(videoKey);
        this.difficulty = requireNonNull(difficulty);
        this.exerciseType = requireNonNull(exerciseType);
        this.equipmentId = requireNonNull(equipmentId);
        this.instructions = new ArrayList<>(instructions);
    }

    public static Exercise create(
            String name,
            String thumbnailKey,
            String videoKey,
            Difficulty difficulty,
            ExerciseType exerciseType,
            UUID equipmentId,
            List<Instruction> instructions
    ) {
        return new Exercise(name, thumbnailKey, videoKey, difficulty, exerciseType, equipmentId, instructions);
    }

    /**
     * 유사 운동 판정은 키에 담긴 영문 동작 토큰(arnold, chin-up 등)만 본다.
     * 디렉토리·확장자가 토큰 매칭에 섞여 오분류를 내지 않도록 파일명만 떼어낸다.
     */
    public String movementToken() {
        String fileName = thumbnailKey.substring(thumbnailKey.lastIndexOf('/') + 1);
        int extensionAt = fileName.lastIndexOf('.');
        return extensionAt < 0 ? fileName : fileName.substring(0, extensionAt);
    }

    public List<UUID> muscleIds() {
        return exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).toList();
    }

    public List<UUID> muscleIdsOf(MuscleRole role) {
        return exerciseMuscles.stream()
                .filter(exerciseMuscle -> exerciseMuscle.getRole() == role)
                .map(ExerciseMuscle::getMuscleId)
                .toList();
    }
}
