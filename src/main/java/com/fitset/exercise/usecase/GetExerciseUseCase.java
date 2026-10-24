package com.fitset.exercise.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Equipment;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.exercise.repository.EquipmentRepository;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.exercise.usecase.output.EquipmentSummaryOutput;
import com.fitset.exercise.usecase.output.InstructionOutput;
import com.fitset.exercise.usecase.output.MuscleSummaryOutput;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetExerciseUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final EquipmentRepository equipmentRepository;
    private final MediaProperties mediaProperties;

    public record Input(
            UUID exerciseId
    ) {
    }

    public record Output(
            UUID id,
            String name,
            Difficulty difficulty,
            ExerciseType exerciseType,
            List<MuscleSummaryOutput> primaryMuscles,
            List<MuscleSummaryOutput> secondaryMuscles,
            EquipmentSummaryOutput equipment,
            List<InstructionOutput> instructions,
            String thumbnailUrl,
            String videoUrl
    ) {

        static Output of(
                Exercise exercise,
                List<ExerciseMuscle> exerciseMuscles,
                List<Muscle> muscles,
                Equipment equipment,
                MediaProperties mediaProperties
        ) {
            Map<UUID, Muscle> muscleById = muscles.stream().collect(toMap(Muscle::getId, identity()));

            return new Output(
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getDifficulty(),
                    exercise.getExerciseType(),
                    MuscleSummaryOutput.ofRole(exerciseMuscles, MuscleRole.PRIMARY, muscleById),
                    MuscleSummaryOutput.ofRole(exerciseMuscles, MuscleRole.SECONDARY, muscleById),
                    EquipmentSummaryOutput.of(equipment, mediaProperties),
                    InstructionOutput.ofAll(exercise.getInstructions()),
                    mediaProperties.url(exercise.getThumbnailKey()),
                    mediaProperties.url(exercise.getVideoKey()));
        }
    }

    public Output execute(Input input) {
        Exercise exercise = exerciseRepository.findById(input.exerciseId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EXERCISE_NOT_FOUND));
        Equipment equipment = equipmentRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(input.exerciseId()));

        return Output.of(
                exercise,
                exerciseMuscles,
                muscleRepository.findAllByIdIn(
                        exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet())),
                equipment,
                mediaProperties);
    }
}
