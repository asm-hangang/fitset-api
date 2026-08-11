package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.InternalExerciseResponse;
import com.fitset.exercise.repository.ExerciseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InternalExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public InternalExerciseResponse getExercise(String slug) {
        Exercise exercise = exerciseRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        return InternalExerciseResponse.from(exercise, mediaUrlFactory);
    }
}
