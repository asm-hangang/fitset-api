package com.fitset.workout.component;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.domain.Exercise;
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
        return findBestSet(userId, exercise)
                .map(PersonalRecordManager::toWorkoutExerciseSet)
                .flatMap(best -> replaceBest(userId, exercise, best));
    }

    private Optional<WorkoutExerciseSetEntity> findBestSet(UUID userId, Exercise exercise) {
        return switch (exercise.exerciseType()) {
            case WEIGHT_AND_REPS ->
                    workoutExerciseSetRepository.findBestByEstimatedOneRepMax(userId, exercise.id());
            case REPS_ONLY -> workoutExerciseSetRepository.findBestByReps(userId, exercise.id());
            case DURATION -> workoutExerciseSetRepository.findBestByDuration(userId, exercise.id());
        };
    }

    private Optional<PersonalRecord> replaceBest(UUID userId, Exercise exercise, WorkoutExerciseSet best) {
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

    private static WorkoutExerciseSet toWorkoutExerciseSet(WorkoutExerciseSetEntity entity) {
        return new WorkoutExerciseSet(entity.getId(), entity.getWeight(),
                entity.getReps(), entity.getDuration(), entity.getRest());
    }

    private PersonalRecord toPersonalRecord(Exercise exercise, WorkoutExerciseSet best, BigDecimal score) {
        return new PersonalRecord(exercise.id(), exercise.exerciseType(),
                best.weight(), best.reps(), best.duration(),
                PersonalRecordScore.estimatedOneRepMaxOrNull(exercise.exerciseType(), score));
    }

    private Optional<PersonalRecordEntity> findRecord(UUID userId, UUID exerciseId) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, Set.of(exerciseId)).stream()
                .findFirst();
    }

    private Set<UUID> exerciseIdsOf(Collection<Exercise> exercises) {
        return exercises.stream().map(Exercise::id).collect(toUnmodifiableSet());
    }
}
