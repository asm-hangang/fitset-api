package com.fitset.api.routine.service;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoutineService {

    private final RoutineRepository routineRepository;

    public Routine getRoutine(UUID loginUserId, UUID routineId) {
        Routine found = routineRepository.findByIdAndDeletedAtIsNull(routineId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
        found.verifyOwner(loginUserId);

        return found;
    }

    public void verifyRoutineExists(UUID routineId) {
        if (routineId != null && !routineRepository.existsByIdAndDeletedAtIsNull(routineId)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
