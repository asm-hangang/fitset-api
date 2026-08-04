package com.fitset.routine.dto;

import com.fitset.exercise.domain.Exercise;
import com.fitset.routine.domain.RoutineExercisePlan;
import com.fitset.routine.domain.RoutineSetPlan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * 루틴 커밋(POST)·전체 수정(PUT) 공용 요청. 스냅샷 전체를 담는다.
 * 하위 항목 id 는 담지 않는다 — 서버가 하위 트리를 전량 교체하며 매 커밋마다 재발급한다.
 * 순서(orderIndex)는 배열 위치로 서버가 재계산하므로 요청에 담지 않는다.
 */
public record RoutineCommitRequest(
        @NotBlank String name,
        Boolean isAiGenerated,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises) {

    /** exerciseId 를 Exercise 로 해석하는 함수를 받아 도메인 계획 객체로 변환한다(해석은 호출자가 주입). */
    public List<RoutineExercisePlan> toPlans(Function<UUID, Exercise> exerciseResolver) {
        return exercises.stream()
                .map(exercise -> new RoutineExercisePlan(
                        exerciseResolver.apply(exercise.exerciseId()),
                        exercise.sets().stream()
                                .map(set -> new RoutineSetPlan(
                                        set.defaultWeight(), set.targetReps(), set.targetDurationSeconds()))
                                .toList()))
                .toList();
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets) {
    }

    public record InnerSetRequest(
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDurationSeconds) {
    }
}
