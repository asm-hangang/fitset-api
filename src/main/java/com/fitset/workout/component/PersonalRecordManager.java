package com.fitset.workout.component;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.PersonalRecordCandidate;
import com.fitset.workout.domain.PersonalRecordScore;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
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

    /** 방금 남긴 운동으로 최고 기록을 갱신하고, 이번에 갈아치운 것만 돌려준다. */
    public List<PersonalRecord> apply(Workout workout) {
        return applyAll(workout.userId(), candidatesOf(workout));
    }

    /**
     * 남아 있는 세트 전부로 최고 기록을 다시 세운다.
     * 기록을 고치거나 지우면 최고 기록이 사라진 세트를 가리킬 수 있어, 그 종목은 통째로 다시 계산한다.
     */
    public void recalculate(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        applyAll(userId, workoutExerciseSetRepository.findCandidatesByUserIdAndExerciseIds(userId, exerciseIds));
    }

    /** 세트를 지우기 전에 참조를 먼저 끊는다. */
    public void deleteAll(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        personalRecordRepository.deleteByUserIdAndExerciseIdIn(userId, exerciseIds);
    }

    private List<PersonalRecord> applyAll(UUID userId, List<PersonalRecordCandidate> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<PersonalRecordCandidate>> candidatesByExerciseId =
                candidates.stream().collect(groupingBy(PersonalRecordCandidate::exerciseId));
        Map<UUID, ExerciseType> typeByExerciseId = typesOf(candidatesByExerciseId.keySet());
        Map<UUID, PersonalRecordEntity> currentByExerciseId =
                currentByExerciseId(userId, candidatesByExerciseId.keySet());

        List<PersonalRecord> renewed = new ArrayList<>();
        candidatesByExerciseId.forEach((exerciseId, exerciseCandidates) ->
                apply(userId, typeByExerciseId.get(exerciseId), exerciseCandidates,
                        currentByExerciseId.get(exerciseId)).ifPresent(renewed::add));

        return List.copyOf(renewed);
    }

    private Optional<PersonalRecord> apply(
            UUID userId,
            ExerciseType exerciseType,
            List<PersonalRecordCandidate> candidates,
            PersonalRecordEntity current
    ) {
        List<PersonalRecordCandidate> recordable = candidates.stream()
                .filter(candidate -> PersonalRecordScore.isRecordable(exerciseType, candidate))
                .toList();
        if (recordable.isEmpty()) {
            return Optional.empty();
        }
        PersonalRecordCandidate best = bestOf(exerciseType, recordable);
        BigDecimal bestScore = PersonalRecordScore.of(exerciseType, best);
        boolean renewed = current == null || bestScore.compareTo(current.score(exerciseType)) > 0;

        PersonalRecordEntity entity = current == null
                ? new PersonalRecordEntity(userId, best.exerciseId())
                : current;
        if (renewed) {
            entity.replaceBest(best.setId(), exerciseType, bestScore);
        }
        applyOneRepMax(exerciseType, recordable, entity);
        if (current == null) {
            personalRecordRepository.save(entity);
        }

        return renewed ? Optional.of(toPersonalRecord(exerciseType, best, entity)) : Optional.empty();
    }

    // 1회로 든 최대 중량은 최고 기록 세트와 다른 세트에서 나올 수 있어 따로 본다.
    private void applyOneRepMax(
            ExerciseType exerciseType,
            List<PersonalRecordCandidate> candidates,
            PersonalRecordEntity entity
    ) {
        if (exerciseType != ExerciseType.WEIGHT_AND_REPS) {
            return;
        }
        candidates.stream()
                .filter(PersonalRecordCandidate::isSingleRep)
                .map(PersonalRecordCandidate::weight)
                .max(naturalOrder())
                .filter(oneRepMax -> entity.getOneRepMax() == null
                        || oneRepMax.compareTo(entity.getOneRepMax()) > 0)
                .ifPresent(entity::replaceOneRepMax);
    }

    // 같은 기록이면 먼저 세운 쪽이 최고 기록이다. 넘어서야 갈아치운다.
    private PersonalRecordCandidate bestOf(ExerciseType exerciseType, List<PersonalRecordCandidate> candidates) {
        return candidates.stream()
                .min(comparing((PersonalRecordCandidate candidate) -> PersonalRecordScore.of(exerciseType, candidate))
                        .reversed()
                        .thenComparing(PersonalRecordCandidate::startedAt))
                .orElseThrow();
    }

    private PersonalRecord toPersonalRecord(
            ExerciseType exerciseType,
            PersonalRecordCandidate best,
            PersonalRecordEntity entity
    ) {
        return new PersonalRecord(best.exerciseId(), exerciseType, best.setId(), best.workoutId(),
                best.weight(), best.reps(), best.duration(),
                entity.getEstimatedOneRepMax(), entity.getOneRepMax());
    }

    private List<PersonalRecordCandidate> candidatesOf(Workout workout) {
        return workout.exercises().stream()
                .flatMap(exercise -> exercise.sets().stream()
                        .map(set -> new PersonalRecordCandidate(set.id(), exercise.exerciseId(), workout.id(),
                                workout.startedAt(), set.weight(), set.reps(), set.duration())))
                .toList();
    }

    private Map<UUID, ExerciseType> typesOf(Set<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds).stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));
    }

    private Map<UUID, PersonalRecordEntity> currentByExerciseId(UUID userId, Set<UUID> exerciseIds) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, exerciseIds).stream()
                .collect(toMap(PersonalRecordEntity::getExerciseId, identity()));
    }
}
