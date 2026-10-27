package com.fitset.exercise.usecase.output;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.EquipmentCategory;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.MediaProperties;
import com.fitset.exercise.domain.MuscleCategory;
import com.fitset.exercise.domain.MuscleRole;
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
