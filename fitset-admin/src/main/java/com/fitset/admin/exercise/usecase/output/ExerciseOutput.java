package com.fitset.admin.exercise.usecase.output;

import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.EquipmentCategory;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.MediaProperties;
import com.fitset.core.domain.exercise.MuscleCategory;
import com.fitset.core.domain.exercise.MuscleRole;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ExerciseOutput(
        UUID id,
        String name,
        Difficulty difficulty,
        ExerciseType exerciseType,
        List<MuscleSummaryOutput> primaryMuscles,
        List<MuscleSummaryOutput> secondaryMuscles,
        EquipmentSummaryOutput equipment,
        String thumbnailUrl,
        String videoUrl
) {

    public static ExerciseOutput of(
            Exercise exercise,
            List<ExerciseMuscle> exerciseMuscles,
            Map<UUID, MuscleCategory> muscleById,
            EquipmentCategory equipment,
            MediaProperties mediaProperties
    ) {
        return new ExerciseOutput(
                exercise.getId(),
                exercise.getName(),
                exercise.getDifficulty(),
                exercise.getExerciseType(),
                MuscleSummaryOutput.ofRole(exerciseMuscles, MuscleRole.PRIMARY, muscleById),
                MuscleSummaryOutput.ofRole(exerciseMuscles, MuscleRole.SECONDARY, muscleById),
                EquipmentSummaryOutput.of(equipment, mediaProperties),
                mediaProperties.url(exercise.getThumbnailKey()),
                mediaProperties.url(exercise.getVideoKey()));
    }
}
