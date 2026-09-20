package com.fitset.exercise.service;

import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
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

    private final ExerciseReader exerciseReader;

    public List<Exercise> getExercises() {
        return exerciseReader.readAll();
    }

    public List<Exercise> getExercises(Set<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds);
    }

    public Exercise getExercise(UUID exerciseId) {
        return exerciseReader.read(exerciseId);
    }
}
