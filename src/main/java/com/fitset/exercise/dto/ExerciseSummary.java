package com.fitset.exercise.dto;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.MuscleRole;
import java.util.List;
import java.util.UUID;

/**
 * 종목 목록 항목. 주요/보조 근육을 역할별로 나눠 담는다.
 */
public record ExerciseSummary(
        UUID id,
        String name,
        String slug,
        Difficulty difficulty,
        List<MuscleRef> primaryMuscles,
        List<MuscleRef> secondaryMuscles,
        String thumbnailUrl,
        String videoUrl) {

    public static ExerciseSummary from(Exercise exercise) {
        return new ExerciseSummary(
                exercise.getId(),
                exercise.getName(),
                exercise.getSlug(),
                exercise.getDifficulty(),
                toRefs(exercise, MuscleRole.PRIMARY),
                toRefs(exercise, MuscleRole.SECONDARY),
                exercise.getThumbnailUrl(),
                exercise.getVideoUrl());
    }

    private static List<MuscleRef> toRefs(Exercise exercise, MuscleRole role) {
        return exercise.musclesOf(role).stream().map(MuscleRef::from).toList();
    }
}
