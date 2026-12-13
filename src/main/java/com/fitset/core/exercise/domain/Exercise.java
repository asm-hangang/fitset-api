package com.fitset.core.exercise.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exercise")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exercise extends BaseEntity implements ThumbnailOwner {

    private static final int MAX_NAME_LENGTH = 255;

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
    private List<Instruction> instructions;

    @OneToMany(mappedBy = "exercise", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 100)
    private final List<ExerciseMuscle> muscles = new ArrayList<>();

    public Exercise(
            String name,
            String thumbnailKey,
            String videoKey,
            Difficulty difficulty,
            ExerciseType exerciseType,
            UUID equipmentId,
            List<Instruction> instructions) {
        verifyInstructions(instructions);
        this.name = name;
        this.thumbnailKey = thumbnailKey;
        this.videoKey = videoKey;
        this.difficulty = difficulty;
        this.exerciseType = exerciseType;
        this.equipmentId = equipmentId;
        this.instructions = List.copyOf(instructions);
    }

    public void update(String name, Difficulty difficulty, UUID equipmentId, List<Instruction> instructions) {
        verifyName(name);
        verifyInstructions(instructions);
        this.name = name;
        this.difficulty = difficulty;
        this.equipmentId = equipmentId;
        this.instructions = List.copyOf(instructions);
        markUpdated();
    }

    private static void verifyName(String name) {
        if (name.length() > MAX_NAME_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyInstructions(List<Instruction> instructions) {
        if (IntStream.range(0, instructions.size())
                .anyMatch(i -> instructions.get(i).stepOrder() != i + 1)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public ExerciseMuscle addMuscle(UUID muscleId, MuscleRole role) {
        ExerciseMuscle muscle = new ExerciseMuscle(this, muscleId, role);
        muscles.add(muscle);

        return muscle;
    }

    public void replaceMuscles(Collection<UUID> primaryMuscleIds, Collection<UUID> secondaryMuscleIds) {
        verifyRoles(primaryMuscleIds, secondaryMuscleIds);
        muscles.removeIf(muscle -> !muscle.isAmong(primaryMuscleIds, secondaryMuscleIds));
        addMissingMuscles(primaryMuscleIds, MuscleRole.PRIMARY);
        addMissingMuscles(secondaryMuscleIds, MuscleRole.SECONDARY);
    }

    private static void verifyRoles(Collection<UUID> primaryMuscleIds, Collection<UUID> secondaryMuscleIds) {
        if (primaryMuscleIds.stream().anyMatch(secondaryMuscleIds::contains)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private void addMissingMuscles(Collection<UUID> muscleIds, MuscleRole role) {
        List<UUID> existingIds = muscleIdsOf(role);
        muscleIds.stream()
                .distinct()
                .filter(muscleId -> !existingIds.contains(muscleId))
                .forEach(muscleId -> addMuscle(muscleId, role));
    }

    public Set<UUID> muscleIds() {
        return muscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet());
    }

    public List<UUID> muscleIdsOf(MuscleRole role) {
        return muscles.stream()
                .filter(muscle -> muscle.getRole() == role)
                .map(ExerciseMuscle::getMuscleId)
                .toList();
    }

    @Override
    public void changeThumbnail(String thumbnailKey) {
        this.thumbnailKey = thumbnailKey;
        markUpdated();
    }

    public List<Instruction> getInstructions() {
        return Collections.unmodifiableList(instructions);
    }

    public List<ExerciseMuscle> getMuscles() {
        return Collections.unmodifiableList(muscles);
    }
}
