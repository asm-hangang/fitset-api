package com.fitset.internal.service;

import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.internal.dto.InternalExerciseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalExerciseService {

    private final ExerciseQueryService exerciseQueryService;
    private final MediaUrlFactory mediaUrlFactory;

    public InternalExerciseResponse getExercise(String slug) {
        return InternalExerciseResponse.from(exerciseQueryService.getExerciseEntityBySlug(slug), mediaUrlFactory);
    }
}
