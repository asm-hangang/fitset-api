package com.fitset.core.training.domain;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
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
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
        name = "workout",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_workout_client",
                        columnNames = {"user_id", "client_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout extends BaseEntity {

    private static final BigDecimal WEIGHT_TRAINING_MET = new BigDecimal("3.5");
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int FULL_ACTIVATION = 100;
    private static final int MAX_EXERCISES = 100;
    private static final Duration MAX_PERIOD = Duration.ofHours(24);
    private static final Duration CLOCK_SKEW_TOLERANCE = Duration.ofMinutes(5);

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "routine_id")
    private @Nullable UUID routineId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "active_duration_seconds", nullable = false)
    private int activeDuration;

    @Column(name = "total_volume", nullable = false)
    private BigDecimal totalVolume = BigDecimal.ZERO;

    @Column(name = "deleted_at")
    private @Nullable Instant deletedAt;

    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<WorkoutExercise> exercises = new ArrayList<>();

    // 역방향 OneToOne은 목록 한 건마다 심박 조회를 실행한다. 공유 PK로 한 건만 허용하고 배치로 읽는다.
    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 100)
    @Getter(AccessLevel.NONE)
    private final List<WorkoutHeartRate> heartRates = new ArrayList<>();

    public Workout(
            UUID userId,
            UUID clientId,
            @Nullable UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration) {
        verifyPeriod(startedAt, endedAt, activeDuration);
        this.userId = userId;
        this.clientId = clientId;
        this.routineId = routineId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
    }

    public Workout(
            UUID userId,
            UUID clientId,
            @Nullable UUID routineId,
            Instant startedAt,
            Instant endedAt,
            int activeDuration,
            List<WorkoutExercise.Spec> exercises) {
        this(userId, clientId, routineId, startedAt, endedAt, activeDuration);
        replaceExercises(exercises);
    }

    private static void verifyPeriod(Instant startedAt, Instant endedAt, int activeDuration) {
        if (activeDuration < 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        if (endedAt.isBefore(startedAt) || Duration.between(startedAt, endedAt).compareTo(MAX_PERIOD) > 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        if (endedAt.isAfter(Instant.now().plus(CLOCK_SKEW_TOLERANCE))) {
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

    public void deleteBy(UUID actorId) {
        verifyOwner(actorId);
        this.deletedAt = Instant.now();
        heartRates.clear();
    }

    public void recordHeartRate(int averageBpm, int maxBpm, List<HeartRateBar> bars, List<Integer> zoneSeconds) {
        if (!heartRates.isEmpty()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        heartRates.add(new WorkoutHeartRate(this, averageBpm, maxBpm, bars, zoneSeconds));
    }

    public @Nullable WorkoutHeartRate heartRate() {
        return heartRates.isEmpty() ? null : heartRates.getFirst();
    }

    public Editor editBy(UUID actorId) {
        verifyOwner(actorId);
        return new Editor();
    }

    public final class Editor {
        private Editor() {}

        public void update(
                @Nullable UUID routineId,
                Instant startedAt,
                Instant endedAt,
                int activeDuration,
                List<WorkoutExercise.Spec> replacements) {
            verifyPeriod(startedAt, endedAt, activeDuration);
            replaceExercises(replacements);
            Workout.this.routineId = routineId;
            Workout.this.startedAt = startedAt;
            Workout.this.endedAt = endedAt;
            Workout.this.activeDuration = activeDuration;
            markUpdated();
        }
    }

    private void replaceExercises(List<WorkoutExercise.Spec> replacements) {
        if (replacements.isEmpty() || replacements.size() > MAX_EXERCISES) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        List<WorkoutExercise> updated = new ArrayList<>();
        for (WorkoutExercise.Spec spec : replacements) {
            updated.add(new WorkoutExercise(this, spec, updated.size()));
        }
        totalVolume = updated.stream()
                .flatMap(exercise -> exercise.getSets().stream())
                .map(WorkoutExerciseSet::volume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        exercises.clear();
        exercises.addAll(updated);
    }

    public WorkoutExercise addExercise(UUID exerciseId) {
        if (exercises.size() >= MAX_EXERCISES) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        WorkoutExercise exercise = new WorkoutExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExercise::getExerciseId).collect(toUnmodifiableSet());
    }

    void addVolume(BigDecimal volume) {
        this.totalVolume = totalVolume.add(volume);
    }

    public int calories(BigDecimal bodyWeight) {
        return WEIGHT_TRAINING_MET
                .multiply(bodyWeight)
                .multiply(BigDecimal.valueOf(activeDuration))
                .divide(SECONDS_PER_HOUR, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public int pause() {
        return (int) Duration.between(startedAt, endedAt).toSeconds() - activeDuration;
    }

    public int setCount() {
        return exercises.stream()
                .mapToInt(exercise -> exercise.getSets().size())
                .sum();
    }

    public @Nullable BigDecimal maxWeight() {
        return exercises.stream()
                .flatMap(exercise -> exercise.getSets().stream())
                .map(WorkoutExerciseSet::getWeight)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    public List<MuscleCategory> primaryMuscles(ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        return musclesOf(MuscleRole.PRIMARY, exerciseMuscles, muscles);
    }

    public List<MuscleCategory> secondaryMuscles(ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        Set<UUID> primaryIds = primaryMuscles(exerciseMuscles, muscles).stream()
                .map(MuscleCategory::getId)
                .collect(toUnmodifiableSet());

        return musclesOf(MuscleRole.SECONDARY, exerciseMuscles, muscles).stream()
                .filter(muscle -> !primaryIds.contains(muscle.getId()))
                .toList();
    }

    private List<MuscleCategory> musclesOf(
            MuscleRole role, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return exercises.stream()
                .flatMap(exercise -> exerciseMuscles.muscleIdsOf(exercise.getExerciseId(), role).stream())
                .distinct()
                .map(muscleById::get)
                .toList();
    }

    public Map<UUID, Integer> muscleActivations(ExerciseMuscles exerciseMuscles) {
        Map<UUID, Double> effectiveSetsByMuscleId = exercises.stream()
                .flatMap(exercise -> exerciseMuscles.ofExercise(exercise.getExerciseId()).stream()
                        .map(exerciseMuscle -> Map.entry(
                                exerciseMuscle.getMuscleId(),
                                exercise.getSets().size()
                                        * exerciseMuscle.getRole().getWeight())))
                .collect(toMap(Map.Entry::getKey, Map.Entry::getValue, Double::sum));
        double maxEffectiveSets = effectiveSetsByMuscleId.values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);

        return effectiveSetsByMuscleId.entrySet().stream().collect(toMap(Map.Entry::getKey, entry ->
                (int) Math.round(entry.getValue() / maxEffectiveSets * FULL_ACTIVATION)));
    }

    public String title(ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        ZonedDateTime started = startedAt.atZone(KST);
        String weekday = started.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN);
        String timeOfDay = timeOfDayOf(started.getHour());
        List<MuscleCategory> primaryMuscles = primaryMuscles(exerciseMuscles, muscles);
        if (primaryMuscles.isEmpty()) {
            return "%s %s 운동".formatted(weekday, timeOfDay);
        }

        return "%s %s %s 운동"
                .formatted(
                        weekday,
                        timeOfDay,
                        primaryMuscles.stream().map(MuscleCategory::getName).collect(joining("·")));
    }

    private static String timeOfDayOf(int hour) {
        if (hour < 6) {
            return "새벽";
        }
        if (hour < 12) {
            return "아침";
        }
        if (hour < 18) {
            return "오후";
        }
        if (hour < 22) {
            return "저녁";
        }

        return "밤";
    }

    public List<WorkoutExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }
}
