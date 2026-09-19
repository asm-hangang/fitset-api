package com.fitset.workout.component;

import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.toUnmodifiableSet;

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
import java.util.Collection;
import java.util.List;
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

    public List<PersonalRecord> renew(UUID userId, Collection<Exercise> exercises) {
        return exercises.stream()
                .map(exercise -> renew(userId, exercise))
                .flatMap(Optional::stream)
                .toList();
    }

    public void deleteAll(UUID userId, Collection<Exercise> exercises) {
        if (exercises.isEmpty()) {
            return;
        }
        personalRecordRepository.deleteByUserIdAndExerciseIdIn(userId, exerciseIdsOf(exercises));
    }

    private Optional<PersonalRecord> renew(UUID userId, Exercise exercise) {
        List<WorkoutExerciseSet> recordableSets = findRecordableSets(userId, exercise);
        if (recordableSets.isEmpty()) {
            return Optional.empty();
        }
        WorkoutExerciseSet best = highestOf(exercise.exerciseType(), recordableSets);
        BigDecimal score = PersonalRecordScore.of(exercise.exerciseType(), best);
        PersonalRecordEntity record = findRecord(userId, exercise.id()).orElse(null);
        if (record == null) {
            personalRecordRepository.save(new PersonalRecordEntity(userId, exercise.id(), best.id(), score));
            return Optional.of(toPersonalRecord(exercise, best, score));
        }

        BigDecimal previousScore = record.getScore();
        record.replaceBest(best.id(), score);

        return score.compareTo(previousScore) > 0
                ? Optional.of(toPersonalRecord(exercise, best, score))
                : Optional.empty();
    }

    private List<WorkoutExerciseSet> findRecordableSets(UUID userId, Exercise exercise) {
        return workoutExerciseSetRepository.findByUserIdAndExerciseId(userId, exercise.id()).stream()
                .map(PersonalRecordManager::toWorkoutExerciseSet)
                .filter(set -> PersonalRecordScore.isRecordable(exercise.exerciseType(), set))
                .toList();
    }

    private WorkoutExerciseSet highestOf(ExerciseType exerciseType, List<WorkoutExerciseSet> sets) {
        return sets.stream()
                .max(comparing(set -> PersonalRecordScore.of(exerciseType, set)))
                .orElseThrow();
    }

    private static WorkoutExerciseSet toWorkoutExerciseSet(WorkoutExerciseSetEntity entity) {
        return new WorkoutExerciseSet(entity.getId(), entity.getWeight(),
                entity.getReps(), entity.getDuration(), entity.getRest());
    }

    private PersonalRecord toPersonalRecord(Exercise exercise, WorkoutExerciseSet best, BigDecimal score) {
        return new PersonalRecord(exercise.id(), exercise.exerciseType(),
                best.weight(), best.reps(), best.duration(),
                exercise.exerciseType() == ExerciseType.WEIGHT_AND_REPS ? score : null);
    }

    private Optional<PersonalRecordEntity> findRecord(UUID userId, UUID exerciseId) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, Set.of(exerciseId)).stream()
                .findFirst();
    }

    private Set<UUID> exerciseIdsOf(Collection<Exercise> exercises) {
        return exercises.stream().map(Exercise::id).collect(toUnmodifiableSet());
    }
}
