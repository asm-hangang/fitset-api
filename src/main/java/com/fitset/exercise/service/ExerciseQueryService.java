package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseQueryService {

    private final ExerciseRepository exerciseRepository;
    private final MediaUrlFactory mediaUrlFactory;

    public List<ExerciseResponse> getExercises() {
        return exerciseRepository.findAll().stream()
                .map(exercise -> ExerciseResponse.from(exercise, mediaUrlFactory))
                .toList();
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        return ExerciseDetailResponse.from(exercise, mediaUrlFactory);
    }

    // 다른 도메인이 종목 엔티티(연관 매핑용)를 필요로 할 때 쓰는 내부 조회. 응답 DTO가 아닌 엔티티를 반환한다.
    public Exercise getExerciseEntity(UUID exerciseId) {
        return exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }

    // 내부 API 는 종목을 slug 로 식별한다.
    public Exercise getExerciseEntityBySlug(String slug) {
        return exerciseRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }
}
