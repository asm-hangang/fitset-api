package com.fitset.workout.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset._common.domain.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "workout_history",
        uniqueConstraints = @UniqueConstraint(name = "uk_workout_history_client", columnNames = {"user_id", "client_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout extends BaseEntity {

    private static final BigDecimal WEIGHT_TRAINING_MET = new BigDecimal("3.5");
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "workout_template_id")
    private UUID workoutTemplateId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "active_duration", nullable = false)
    private int activeDuration;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private final List<WorkoutExercise> exercises = new ArrayList<>();

    public Workout(
            UUID userId,
            UUID clientId,
            UUID workoutTemplateId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration
    ) {
        verifyPeriod(startedAt, endedAt, activeDuration);
        this.userId = userId;
        this.clientId = clientId;
        this.workoutTemplateId = workoutTemplateId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
    }

    private static void verifyPeriod(Instant startedAt, Instant endedAt, int activeDuration) {
        if (endedAt.isBefore(startedAt)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        if (activeDuration > Duration.between(startedAt, endedAt).toSeconds()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    public void verifyNotDeleted() {
        if (deletedAt != null) {
            throw new FitsetClientErrorException(ClientErrorCode.WORKOUT_DELETED);
        }
    }

    public void delete() {
        this.deletedAt = Instant.now();
    }

    public void replaceWith(Workout source) {
        this.workoutTemplateId = source.workoutTemplateId;
        this.startedAt = source.startedAt;
        this.endedAt = source.endedAt;
        this.activeDuration = source.activeDuration;
        exercises.clear();
        source.exercises.forEach(this::copy);
        markUpdated();
    }

    private void copy(WorkoutExercise source) {
        WorkoutExercise added = addExercise(source.getExerciseId());
        source.getSets().forEach(set ->
                added.addSet(set.getWeight(), set.getReps(), set.getDuration(), set.getRest()));
    }

    public WorkoutExercise addExercise(UUID exerciseId) {
        WorkoutExercise exercise = new WorkoutExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExercise::getExerciseId).collect(toUnmodifiableSet());
    }

    public BigDecimal totalVolume() {
        return exercises.stream()
                .flatMap(exercise -> exercise.getSets().stream())
                .map(WorkoutExerciseSet::volume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int calories(BigDecimal bodyWeight) {
        return WEIGHT_TRAINING_MET
                .multiply(bodyWeight)
                .multiply(BigDecimal.valueOf(activeDuration))
                .divide(SECONDS_PER_HOUR, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public int setCount() {
        return exercises.stream().mapToInt(exercise -> exercise.getSets().size()).sum();
    }

    public BigDecimal maxWeight() {
        return exercises.stream()
                .flatMap(exercise -> exercise.getSets().stream())
                .map(WorkoutExerciseSet::getWeight)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }
}
