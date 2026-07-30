package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import java.util.UUID;

public record ExerciseListResponse(List<InnerExerciseResponse> exercises) {

    public static ExerciseListResponse from(List<Exercise> exercises) {
        return new ExerciseListResponse(exercises.stream().map(InnerExerciseResponse::from).toList());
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

        public static InnerExerciseResponse from(Exercise exercise) {
            return new InnerExerciseResponse(
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getSlug(),
                    exercise.getDifficulty(),
                    toMuscleRefs(exercise, MuscleRole.PRIMARY),
                    toMuscleRefs(exercise, MuscleRole.SECONDARY),
                    exercise.getThumbnailUrl(),
                    exercise.getVideoUrl());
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
