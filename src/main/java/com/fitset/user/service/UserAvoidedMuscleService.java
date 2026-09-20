package com.fitset.user.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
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

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleRepository muscleRepository;

    public List<AvoidedMuscleResponse> getAvoidedMuscles(UUID loginUserId) {
        List<UUID> muscleIds = userAvoidedMuscleRepository.findAllByUserId(loginUserId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();

        return AvoidedMuscleResponse.ofAll(muscleRepository.findAllByIdIn(muscleIds));
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, List<UUID> muscleIds) {
        verifyMusclesExist(muscleIds);

        userAvoidedMuscleRepository.deleteAllByUserId(loginUserId);
        userAvoidedMuscleRepository.saveAll(muscleIds.stream()
                .map(muscleId -> new UserAvoidedMuscle(loginUserId, muscleId))
                .toList());
    }

    private void verifyMusclesExist(List<UUID> muscleIds) {
        Set<UUID> distinctIds = Set.copyOf(muscleIds);
        if (muscleRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
