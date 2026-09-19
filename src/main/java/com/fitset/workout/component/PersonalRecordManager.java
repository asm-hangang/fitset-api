package com.fitset.workout.component;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.PersonalRecordScore;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonalRecordManager {

    private final PersonalRecordRepository personalRecordRepository;
    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final ExerciseReader exerciseReader;

    public Optional<PersonalRecord> apply(UUID userId, WorkoutExercise exercise, ExerciseType exerciseType) {
        return renew(userId, exercise.exerciseId(), exerciseType, exercise.sets());
    }

    public void recalculate(UUID userId, Set<UUID> exerciseIds) {
        Map<UUID, List<WorkoutExerciseSet>> setsByExerciseId = findSetsByExerciseId(userId, exerciseIds);
        Map<UUID, ExerciseType> typeByExerciseId = exerciseTypesOf(setsByExerciseId.keySet());
        setsByExerciseId.forEach((exerciseId, sets) ->
                renew(userId, exerciseId, typeByExerciseId.get(exerciseId), sets));
    }

    public void deleteAll(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        personalRecordRepository.deleteByUserIdAndExerciseIdIn(userId, exerciseIds);
    }

    private Optional<PersonalRecord> renew(
            UUID userId,
            UUID exerciseId,
            ExerciseType exerciseType,
            List<WorkoutExerciseSet> sets
    ) {
        List<WorkoutExerciseSet> recordableSets = sets.stream()
                .filter(set -> PersonalRecordScore.isRecordable(exerciseType, set))
                .toList();
        if (recordableSets.isEmpty()) {
            return Optional.empty();
        }
        WorkoutExerciseSet best = highestOf(exerciseType, recordableSets);
        BigDecimal score = PersonalRecordScore.of(exerciseType, best);
        BigDecimal oneRepMax = heaviestSingleRepOf(exerciseType, recordableSets);
        PersonalRecordEntity record = findRecord(userId, exerciseId).orElse(null);
        if (record == null) {
            return Optional.of(saveFirst(userId, exerciseId, exerciseType, best, score, oneRepMax));
        }

        record.raiseOneRepMax(oneRepMax);
        if (!record.isBeatenBy(exerciseType, score)) {
            return Optional.empty();
        }
        record.replaceBest(exerciseType, best.id(), score);

        return Optional.of(toPersonalRecord(record, exerciseType, best));
    }

    private PersonalRecord saveFirst(
            UUID userId,
            UUID exerciseId,
            ExerciseType exerciseType,
            WorkoutExerciseSet best,
            BigDecimal score,
            BigDecimal oneRepMax
    ) {
        PersonalRecordEntity record =
                new PersonalRecordEntity(userId, exerciseId, exerciseType, best.id(), score);
        record.raiseOneRepMax(oneRepMax);

        return toPersonalRecord(personalRecordRepository.save(record), exerciseType, best);
    }

    private WorkoutExerciseSet highestOf(ExerciseType exerciseType, List<WorkoutExerciseSet> sets) {
        return sets.stream()
                .max(comparing(set -> PersonalRecordScore.of(exerciseType, set)))
                .orElseThrow();
    }

    private BigDecimal heaviestSingleRepOf(ExerciseType exerciseType, List<WorkoutExerciseSet> sets) {
        if (exerciseType != ExerciseType.WEIGHT_AND_REPS) {
            return null;
        }

        return sets.stream()
                .filter(set -> set.reps() == 1)
                .map(WorkoutExerciseSet::weight)
                .max(naturalOrder())
                .orElse(null);
    }

    private Map<UUID, List<WorkoutExerciseSet>> findSetsByExerciseId(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return Map.of();
        }
        List<UUID> workoutIds = workoutRepository.findByUserId(userId).stream()
                .map(WorkoutEntity::getId)
                .toList();
        if (workoutIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, UUID> exerciseIdBySetGroupId = workoutExerciseRepository
                .findByWorkoutIdInAndExerciseIdIn(workoutIds, exerciseIds).stream()
                .collect(toMap(WorkoutExerciseEntity::getId, WorkoutExerciseEntity::getExerciseId));
        if (exerciseIdBySetGroupId.isEmpty()) {
            return Map.of();
        }

        return workoutExerciseSetRepository.findByWorkoutExerciseIdIn(exerciseIdBySetGroupId.keySet()).stream()
                .collect(groupingBy(
                        set -> exerciseIdBySetGroupId.get(set.getWorkoutExerciseId()),
                        mapping(PersonalRecordManager::toWorkoutExerciseSet, toList())));
    }

    private static WorkoutExerciseSet toWorkoutExerciseSet(WorkoutExerciseSetEntity entity) {
        return new WorkoutExerciseSet(entity.getId(), entity.getWeight(),
                entity.getReps(), entity.getDuration(), entity.getRest());
    }

    private PersonalRecord toPersonalRecord(
            PersonalRecordEntity record,
            ExerciseType exerciseType,
            WorkoutExerciseSet best
    ) {
        return new PersonalRecord(record.getExerciseId(), exerciseType,
                best.weight(), best.reps(), best.duration(),
                record.getEstimatedOneRepMax(), record.getOneRepMax());
    }

    private Optional<PersonalRecordEntity> findRecord(UUID userId, UUID exerciseId) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, Set.of(exerciseId)).stream()
                .findFirst();
    }

    private Map<UUID, ExerciseType> exerciseTypesOf(Collection<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds).stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));
    }
}
