package com.fitset.exercise.service;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.SimilarExerciseFinder;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.SimilarExercise;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseService {

    private static final int MAX_SIMILAR_EXERCISES = 20;

    private final ExerciseReader exerciseReader;
    private final SimilarExerciseFinder similarExerciseFinder;

    public List<Exercise> getExercises() {
        return exerciseReader.readAll();
    }

    public List<Exercise> getExercises(Set<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds);
    }

    public Exercise getExercise(UUID exerciseId) {
        return exerciseReader.read(exerciseId);
    }

    public List<SimilarExercise> getSimilarExercises(UUID exerciseId, int limit) {
        Exercise target = exerciseReader.read(exerciseId);

        return similarExerciseFinder.find(
                target, exerciseReader.readAll(), Math.clamp(limit, 1, MAX_SIMILAR_EXERCISES));
    }
}
