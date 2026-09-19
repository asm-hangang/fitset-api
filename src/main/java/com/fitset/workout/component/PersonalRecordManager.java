package com.fitset.workout.component;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.PersonalRecordScore;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import java.math.BigDecimal;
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
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final ExerciseReader exerciseReader;

    public List<PersonalRecord> renew(UUID userId, Set<UUID> exerciseIds) {
        return exerciseTypesOf(exerciseIds).entrySet().stream()
                .map(exercise -> renew(userId, exercise.getKey(), exercise.getValue()))
                .flatMap(Optional::stream)
                .toList();
    }

    public void deleteAll(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        personalRecordRepository.deleteByUserIdAndExerciseIdIn(userId, exerciseIds);
    }

    private Optional<PersonalRecord> renew(UUID userId, UUID exerciseId, ExerciseType exerciseType) {
        List<WorkoutExerciseSet> recordableSets = findRecordableSets(userId, exerciseId, exerciseType);
        if (recordableSets.isEmpty()) {
            return Optional.empty();
        }
        WorkoutExerciseSet best = highestOf(exerciseType, recordableSets);
        BigDecimal score = PersonalRecordScore.of(exerciseType, best);
        BigDecimal oneRepMax = heaviestSingleRepOf(exerciseType, recordableSets);
        PersonalRecordEntity record = findRecord(userId, exerciseId).orElse(null);
        if (record == null) {
            personalRecordRepository.save(
                    new PersonalRecordEntity(userId, exerciseId, best.id(), score, oneRepMax));
            return Optional.of(toPersonalRecord(exerciseId, exerciseType, best, score, oneRepMax));
        }

        BigDecimal previousScore = record.getScore();
        record.replaceBest(best.id(), score, oneRepMax);

        return score.compareTo(previousScore) > 0
                ? Optional.of(toPersonalRecord(exerciseId, exerciseType, best, score, oneRepMax))
                : Optional.empty();
    }

    private List<WorkoutExerciseSet> findRecordableSets(
            UUID userId,
            UUID exerciseId,
            ExerciseType exerciseType
    ) {
        return workoutExerciseSetRepository.findByUserIdAndExerciseId(userId, exerciseId).stream()
                .map(PersonalRecordManager::toWorkoutExerciseSet)
                .filter(set -> PersonalRecordScore.isRecordable(exerciseType, set))
                .toList();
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

    private static WorkoutExerciseSet toWorkoutExerciseSet(WorkoutExerciseSetEntity entity) {
        return new WorkoutExerciseSet(entity.getId(), entity.getWeight(),
                entity.getReps(), entity.getDuration(), entity.getRest());
    }

    private PersonalRecord toPersonalRecord(
            UUID exerciseId,
            ExerciseType exerciseType,
            WorkoutExerciseSet best,
            BigDecimal score,
            BigDecimal oneRepMax
    ) {
        return new PersonalRecord(exerciseId, exerciseType,
                best.weight(), best.reps(), best.duration(),
                exerciseType == ExerciseType.WEIGHT_AND_REPS ? score : null, oneRepMax);
    }

    private Optional<PersonalRecordEntity> findRecord(UUID userId, UUID exerciseId) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, Set.of(exerciseId)).stream()
                .findFirst();
    }

    private Map<UUID, ExerciseType> exerciseTypesOf(Set<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds).stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));
    }
}
