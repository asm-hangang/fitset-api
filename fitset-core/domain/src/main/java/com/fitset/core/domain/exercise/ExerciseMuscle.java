package com.fitset.core.domain.exercise;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "exercise_muscle",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_exercise_muscle",
                        columnNames = {"exercise_id", "muscle_id", "role"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExerciseMuscle extends BaseEntity {

    @Column(name = "exercise_id", nullable = false)
    private UUID exerciseId;

    @Column(name = "muscle_id", nullable = false)
    private UUID muscleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleRole role;

    public ExerciseMuscle(UUID exerciseId, UUID muscleId, MuscleRole role) {
        this.exerciseId = exerciseId;
        this.muscleId = muscleId;
        this.role = role;
    }

    public static List<ExerciseMuscle> of(UUID exerciseId, Collection<UUID> primaryIds, Collection<UUID> secondaryIds) {
        verifyRoles(primaryIds, secondaryIds);
        return Stream.concat(
                        primaryIds.stream().map(id -> new ExerciseMuscle(exerciseId, id, MuscleRole.PRIMARY)),
                        secondaryIds.stream().map(id -> new ExerciseMuscle(exerciseId, id, MuscleRole.SECONDARY)))
                .toList();
    }

    private static void verifyRoles(Collection<UUID> primaryIds, Collection<UUID> secondaryIds) {
        if (primaryIds.isEmpty() || primaryIds.stream().anyMatch(secondaryIds::contains)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
