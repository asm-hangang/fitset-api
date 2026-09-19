package com.fitset.workout.component;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.PersonalRecordCandidate;
import com.fitset.workout.domain.PersonalRecordScore;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.math.BigDecimal;
import java.time.Instant;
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

    /** 방금 남긴 종목 하나가 지난 기록을 넘었는지 본다. 넘었으면 갈아치운 기록을 돌려준다. */
    public Optional<PersonalRecord> apply(Workout workout, WorkoutExercise exercise, ExerciseType exerciseType) {
        return renew(workout.userId(), exercise.exerciseId(), exerciseType, candidatesOf(workout, exercise));
    }

    /**
     * 남아 있는 세트 전부로 최고 기록을 다시 세운다.
     * 기록을 고치거나 지우면 최고 기록이 사라진 세트를 가리킬 수 있어, 그 종목은 통째로 다시 계산한다.
     */
    public void recalculate(UUID userId, Set<UUID> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        Map<UUID, List<PersonalRecordCandidate>> candidatesByExerciseId = findCandidates(userId, exerciseIds);
        Map<UUID, ExerciseType> typeByExerciseId = typesOf(candidatesByExerciseId.keySet());
        candidatesByExerciseId.forEach((exerciseId, candidates) ->
                renew(userId, exerciseId, typeByExerciseId.get(exerciseId), candidates));
    }

    /** 세트를 지우기 전에 참조를 먼저 끊는다. */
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
            List<PersonalRecordCandidate> candidates
    ) {
        List<PersonalRecordCandidate> recordable = candidates.stream()
                .filter(candidate -> PersonalRecordScore.isRecordable(exerciseType, candidate))
                .toList();
        if (recordable.isEmpty()) {
            return Optional.empty();
        }
        PersonalRecordCandidate best = bestOf(exerciseType, recordable);
        BigDecimal bestScore = PersonalRecordScore.of(exerciseType, best);
        PersonalRecordEntity current = currentOf(userId, exerciseId);
        boolean renewed = current == null || bestScore.compareTo(current.score(exerciseType)) > 0;

        PersonalRecordEntity entity = current == null ? new PersonalRecordEntity(userId, exerciseId) : current;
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

    private List<PersonalRecordCandidate> candidatesOf(Workout workout, WorkoutExercise exercise) {
        return exercise.sets().stream()
                .map(set -> new PersonalRecordCandidate(set.id(), exercise.exerciseId(), workout.id(),
                        workout.startedAt(), set.weight(), set.reps(), set.duration()))
                .toList();
    }

    // 엔티티 사이에 연관이 없어 운동 -> 종목 -> 세트 순으로 짚어 내려간다.
    private Map<UUID, List<PersonalRecordCandidate>> findCandidates(UUID userId, Set<UUID> exerciseIds) {
        Map<UUID, Instant> startedAtByWorkoutId = workoutRepository.findByUserId(userId).stream()
                .collect(toMap(WorkoutEntity::getId, WorkoutEntity::getStartedAt));
        if (startedAtByWorkoutId.isEmpty()) {
            return Map.of();
        }
        Map<UUID, WorkoutExerciseEntity> exerciseByRowId = workoutExerciseRepository
                .findByWorkoutIdInAndExerciseIdIn(startedAtByWorkoutId.keySet(), exerciseIds).stream()
                .collect(toMap(WorkoutExerciseEntity::getId, row -> row));
        if (exerciseByRowId.isEmpty()) {
            return Map.of();
        }

        return workoutExerciseSetRepository.findByWorkoutExerciseIdIn(exerciseByRowId.keySet()).stream()
                .map(set -> {
                    WorkoutExerciseEntity row = exerciseByRowId.get(set.getWorkoutExerciseId());
                    return new PersonalRecordCandidate(set.getId(), row.getExerciseId(), row.getWorkoutId(),
                            startedAtByWorkoutId.get(row.getWorkoutId()),
                            set.getWeight(), set.getReps(), set.getDuration());
                })
                .collect(groupingBy(PersonalRecordCandidate::exerciseId));
    }

    private PersonalRecord toPersonalRecord(
            ExerciseType exerciseType,
            PersonalRecordCandidate best,
            PersonalRecordEntity entity
    ) {
        return new PersonalRecord(best.exerciseId(), exerciseType, best.workoutId(),
                best.weight(), best.reps(), best.duration(),
                entity.getEstimatedOneRepMax(), entity.getOneRepMax());
    }

    private Map<UUID, ExerciseType> typesOf(Collection<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds).stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));
    }

    private PersonalRecordEntity currentOf(UUID userId, UUID exerciseId) {
        return personalRecordRepository.findByUserIdAndExerciseIdIn(userId, Set.of(exerciseId)).stream()
                .findFirst()
                .orElse(null);
    }
}
