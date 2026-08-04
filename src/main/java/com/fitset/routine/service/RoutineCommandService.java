package com.fitset.routine.service;

import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoutineCommandService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    /** 루틴 신규 커밋(전체 스냅샷). 존재하지 않는 exerciseId 는 EXERCISE_NOT_FOUND. */
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        // TODO(#23): 스냅샷으로 루틴 생성 후 상세 반환
        throw new UnsupportedOperationException("루틴 커밋 미구현 (#23)");
    }

    /** 루틴 전체 수정 — 하위 트리 전량 삭제 후 재삽입. 소유자 아니면 ROUTINE_FORBIDDEN, 없으면 ROUTINE_NOT_FOUND. */
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        // TODO(#23): 소유권 검증 → 하위 종목·세트 전량 삭제 → 스냅샷 재삽입 → 상세 반환
        throw new UnsupportedOperationException("루틴 전체 수정 미구현 (#23)");
    }

    /** 루틴 삭제(하위 CASCADE). 소유자 아니면 ROUTINE_FORBIDDEN, 없으면 ROUTINE_NOT_FOUND. */
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        // TODO(#23): 소유권 검증 → 삭제
        throw new UnsupportedOperationException("루틴 삭제 미구현 (#23)");
    }
}
