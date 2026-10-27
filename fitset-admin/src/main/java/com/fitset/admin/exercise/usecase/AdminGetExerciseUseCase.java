package com.fitset.admin.exercise.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.admin.exercise.usecase.output.EquipmentSummaryOutput;
import com.fitset.admin.exercise.usecase.output.InstructionOutput;
import com.fitset.admin.exercise.usecase.output.MuscleSummaryOutput;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.MuscleRole;
import com.fitset.core.domain.exercise.repository.EquipmentCategoryRepository;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminGetExerciseUseCase {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final EquipmentCategoryRepository equipmentCategoryRepository;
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
                List<MuscleCategory> muscles,
                EquipmentCategory equipment,
                MediaProperties mediaProperties
        ) {
            Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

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
        EquipmentCategory equipment = equipmentCategoryRepository.findById(exercise.getEquipmentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.EQUIPMENT_NOT_FOUND));
        List<ExerciseMuscle> exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(List.of(input.exerciseId()));

        return Output.of(
                exercise,
                exerciseMuscles,
                muscleCategoryRepository.findAllByIdIn(
                        exerciseMuscles.stream().map(ExerciseMuscle::getMuscleId).collect(toUnmodifiableSet())),
                equipment,
                mediaProperties);
    }
}
