package com.fitset.exercise.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.MediaUrlFactory;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.dto.ExerciseDetailResponse;
import com.fitset.exercise.dto.ExerciseResponse;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.repository.ExerciseRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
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
        return exerciseRepository.findAllWithMusclesAndEquipment().stream()
                .map(exercise -> ExerciseResponse.from(exercise, mediaUrlFactory))
                .toList();
    }

    public ExerciseDetailResponse getExercise(UUID exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
        return ExerciseDetailResponse.from(exercise, mediaUrlFactory);
    }

    /**
     * 다른 도메인이 종목을 참조할 때 쓴다. ID 하나라도 없으면 실패시켜, 존재 확인과 값 조회를 한 번에 끝낸다.
     */
    public Map<UUID, ExerciseSummary> getExerciseSummaries(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, ExerciseSummary> summaries = exerciseRepository.findSummariesByIds(distinctIds).stream()
                .collect(Collectors.toMap(ExerciseSummary::id, Function.identity()));
        if (summaries.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        return summaries;
    }

    public Exercise getExerciseEntityBySlug(String slug) {
        return exerciseRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
    }
}
