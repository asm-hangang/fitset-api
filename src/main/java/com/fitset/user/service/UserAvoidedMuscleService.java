package com.fitset.user.service;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.user.component.UserAvoidedMuscleReader;
import com.fitset.user.component.UserAvoidedMuscleWriter;
import com.fitset.user.dto.AvoidedMuscleResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserAvoidedMuscleService {

    private final UserAvoidedMuscleReader userAvoidedMuscleReader;
    private final UserAvoidedMuscleWriter userAvoidedMuscleWriter;
    private final MuscleRepository muscleRepository;

    public List<AvoidedMuscleResponse> getAvoidedMuscles(UUID loginUserId) {
        return AvoidedMuscleResponse.ofAll(
                muscleRepository.findAllByIdIn(userAvoidedMuscleReader.readMuscleIdsOwnedBy(loginUserId)));
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, List<UUID> muscleIds) {
        verifyMusclesExist(muscleIds);

        userAvoidedMuscleWriter.replaceAll(loginUserId, muscleIds);
    }

    private void verifyMusclesExist(List<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (muscleRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new BusinessException(ErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
