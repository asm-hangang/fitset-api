package com.fitset.api.routine.service;

import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoutineOwnershipService {

    private final RoutineRepository routineRepository;

    public Routine getOwnedRoutine(UUID loginUserId, UUID routineId) {
        Routine found = routineRepository.getByIdAndDeletedAtIsNull(routineId);
        found.verifyOwner(loginUserId);

        return found;
    }
}
