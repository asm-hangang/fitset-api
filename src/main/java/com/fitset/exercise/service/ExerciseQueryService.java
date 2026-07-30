package com.fitset.exercise.service;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.dto.ExerciseListResponse;
import com.fitset.exercise.repository.ExerciseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseQueryService {

    private final ExerciseRepository exerciseRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public ExerciseListResponse getExercises() {
        return ExerciseListResponse.from(exerciseRepository.findAll(), mediaUrlFactory);
    }
}
