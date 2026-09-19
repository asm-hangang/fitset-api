package com.fitset.workout.component;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.PersonalRecordCandidate;
import com.fitset.workout.entity.PersonalRecordEntity;
import com.fitset.workout.repository.PersonalRecordRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PersonalRecordFinder {

    private final PersonalRecordRepository personalRecordRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;
    private final ExerciseReader exerciseReader;

    /** 기록이 없는 종목은 결과에서 빠진다. */
    public List<PersonalRecord> findAllOwnedBy(UUID userId, Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return List.of();
        }
        List<PersonalRecordEntity> entities =
                personalRecordRepository.findByUserIdAndExerciseIdIn(userId, distinctIds);
        if (entities.isEmpty()) {
            return List.of();
        }

        return toPersonalRecords(entities);
    }

    // 최고 기록 세트의 실제 값과 어느 운동이었는지는 세트에 있다. 기록 쪽에 다시 적어 두지 않는다.
    private List<PersonalRecord> toPersonalRecords(List<PersonalRecordEntity> entities) {
        Map<UUID, PersonalRecordCandidate> setById = workoutExerciseSetRepository
                .findCandidatesByIds(entities.stream().map(PersonalRecordEntity::getSetId).toList()).stream()
                .collect(toMap(PersonalRecordCandidate::setId, identity()));
        Map<UUID, Exercise> exerciseById =
                exerciseReader.readAllByIds(entities.stream().map(PersonalRecordEntity::getExerciseId).toList())
                        .stream().collect(toMap(Exercise::id, identity()));

        return entities.stream()
                .map(entity -> toPersonalRecord(entity, setById.get(entity.getSetId()),
                        exerciseById.get(entity.getExerciseId())))
                .toList();
    }

    private PersonalRecord toPersonalRecord(
            PersonalRecordEntity entity,
            PersonalRecordCandidate set,
            Exercise exercise
    ) {
        return new PersonalRecord(entity.getExerciseId(), exercise.exerciseType(), entity.getSetId(),
                set.workoutId(), set.weight(), set.reps(), set.duration(),
                entity.getEstimatedOneRepMax(), entity.getOneRepMax());
    }
}
