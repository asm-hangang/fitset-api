package com.fitset.routine;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RoutineReader {

    private final RoutineRepository routineRepository;

    public Routine read(UUID routineId) {
        return routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
    }

    public List<Routine> readAllOwnedBy(UUID userId) {
        return routineRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);
    }

    // 워크아웃은 루틴 없이도 만들 수 있어, 지정된 경우에만 존재를 확인한다.
    public void verifyExistsIfPresent(UUID routineId) {
        if (routineId != null && !routineRepository.existsById(routineId)) {
            throw new BusinessException(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
