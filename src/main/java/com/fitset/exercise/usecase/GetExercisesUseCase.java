package com.fitset.exercise.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.exercise.usecase.output.ExerciseOutput;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetExercisesUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final EquipmentRepository equipmentRepository;
    private final MediaProperties mediaProperties;

    public record Output(
            List<ExerciseOutput> items
    ) {

        static Output of(
                List<Exercise> exercises,
                List<ExerciseMuscle> exerciseMuscles,
                List<Muscle> muscles,
                List<Equipment> equipments,
                MediaProperties mediaProperties
        ) {
            Map<UUID, List<ExerciseMuscle>> musclesByExerciseId =
                    exerciseMuscles.stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
            Map<UUID, Muscle> muscleById = muscles.stream().collect(toMap(Muscle::getId, identity()));
            Map<UUID, Equipment> equipmentById = equipments.stream().collect(toMap(Equipment::getId, identity()));

            return new Output(exercises.stream()
                    .map(exercise -> ExerciseOutput.of(
                            exercise,
                            musclesByExerciseId.getOrDefault(exercise.getId(), List.of()),
                            muscleById,
                            equipmentById.get(exercise.getEquipmentId()),
                            mediaProperties))
                    .toList());
        }
    }

    public Output execute() {
        List<Exercise> exercises = exerciseRepository.findAll();

        return Output.of(
                exercises,
                exerciseMuscleRepository.findByExerciseIdIn(exercises.stream().map(Exercise::getId).toList()),
                muscleRepository.findAll(),
                equipmentRepository.findAll(),
                mediaProperties);
    }
}
