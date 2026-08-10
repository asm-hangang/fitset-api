package com.fitset.exercise.dto;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import java.util.Comparator;
import java.util.List;

public record InternalExerciseResponse(
        String slug,
        String name,
        List<String> primaryMuscles,
        List<String> secondaryMuscles,
        String equipment,
        Difficulty difficulty,
        String thumbnailUrl,
        String videoUrl,
        List<String> instructions) {

    public static InternalExerciseResponse from(Exercise exercise, MediaUrlFactory mediaUrlFactory) {
        return new InternalExerciseResponse(
                exercise.getSlug(),
                exercise.getName(),
                muscleSlugs(exercise, MuscleRole.PRIMARY),
                muscleSlugs(exercise, MuscleRole.SECONDARY),
                exercise.getEquipment().getSlug(),
                exercise.getDifficulty(),
                mediaUrlFactory.exerciseThumbnailUrl(exercise.getSlug()),
                mediaUrlFactory.exerciseVideoUrl(exercise.getSlug()),
                instructions(exercise));
    }

    private static List<String> muscleSlugs(Exercise exercise, MuscleRole role) {
        return exercise.musclesOf(role).stream().map(Muscle::getSlug).toList();
    }

    // 저장은 {stepOrder, content} 객체 배열이지만 와이어에서는 순서대로 평탄화한 문장 배열로 고정한다.
    private static List<String> instructions(Exercise exercise) {
        return exercise.getInstructions().stream()
                .sorted(Comparator.comparingInt(Instruction::stepOrder))
                .map(Instruction::content)
                .toList();
    }
}
