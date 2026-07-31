package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import java.util.UUID;

public record ExerciseListResponse(List<InnerExerciseResponse> exercises) {

    public static ExerciseListResponse from(List<Exercise> exercises, MediaUrlFactory mediaUrlFactory) {
        return new ExerciseListResponse(
                exercises.stream().map(exercise -> InnerExerciseResponse.from(exercise, mediaUrlFactory)).toList());
    }

    public record InnerExerciseResponse(
            UUID id,
            String name,
            String slug,
            Difficulty difficulty,
            List<InnerMuscleResponse> primaryMuscles,
            List<InnerMuscleResponse> secondaryMuscles,
            String thumbnailUrl,
            String videoUrl) {

        public static InnerExerciseResponse from(Exercise exercise, MediaUrlFactory mediaUrlFactory) {
            return new InnerExerciseResponse(
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getSlug(),
                    exercise.getDifficulty(),
                    toMuscleRefs(exercise, MuscleRole.PRIMARY),
                    toMuscleRefs(exercise, MuscleRole.SECONDARY),
                    mediaUrlFactory.exerciseThumbnailUrl(exercise.getSlug()),
                    mediaUrlFactory.exerciseVideoUrl(exercise.getSlug()));
        }

        private static List<InnerMuscleResponse> toMuscleRefs(Exercise exercise, MuscleRole role) {
            return exercise.musclesOf(role).stream().map(InnerMuscleResponse::from).toList();
        }
    }

    public record InnerMuscleResponse(UUID id, String name) {

        public static InnerMuscleResponse from(Muscle muscle) {
            return new InnerMuscleResponse(muscle.getId(), muscle.getName());
        }
    }
}
