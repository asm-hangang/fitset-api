package com.fitset.routine.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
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
