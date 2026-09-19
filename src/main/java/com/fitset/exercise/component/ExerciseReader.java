package com.fitset.exercise.component;

import static java.util.stream.Collectors.groupingBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.entity.ExerciseEntity;
import com.fitset.exercise.entity.ExerciseMuscleEntity;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExerciseReader {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public Exercise read(UUID exerciseId) {
        return exerciseRepository.findById(exerciseId)
                .map(entity -> readAll(List.of(entity)).getFirst())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }

    public List<Exercise> readAll() {
        return readAll(exerciseRepository.findAll());
    }

    public List<Exercise> readAllByIds(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return List.of();
        }

        List<ExerciseEntity> entities = exerciseRepository.findAllByIdIn(distinctIds);
        if (entities.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        return readAll(entities);
    }

    private List<Exercise> readAll(List<ExerciseEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ExerciseMuscleEntity>> musclesByExerciseId =
                exerciseMuscleRepository.findByExerciseIdIn(entities.stream().map(ExerciseEntity::getId).toList())
                        .stream()
                        .collect(groupingBy(ExerciseMuscleEntity::getExerciseId));
        return entities.stream()
                .map(entity -> toExercise(entity, musclesByExerciseId.getOrDefault(entity.getId(), List.of())))
                .toList();
    }

    private Exercise toExercise(ExerciseEntity entity, List<ExerciseMuscleEntity> muscles) {
        return new Exercise(entity.getId(), entity.getName(),
                mediaUrlFactory.url(entity.getThumbnailKey()), mediaUrlFactory.url(entity.getVideoKey()),
                entity.getDifficulty(), entity.getExerciseType(), entity.getEquipmentId(), entity.getInstructions(),
                muscles.stream()
                        .map(muscle -> new ExerciseMuscle(muscle.getId(), muscle.getMuscleId(), muscle.getRole()))
                        .toList());
    }
}
