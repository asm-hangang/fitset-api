package com.fitset.api.user.usecase;

import com.fitset.api.user.usecase.mapper.UpdateAvoidedMusclesMapper;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.user.UserAvoidedMuscle;
import com.fitset.core.domain.user.repository.UserAvoidedMuscleRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateAvoidedMusclesUseCase {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId,
            List<UUID> muscleIds
    ) {
    }

    public void execute(Input input) {
        Set<UUID> muscleIds = Set.copyOf(input.muscleIds());
        if (muscleCategoryRepository.countByIdIn(muscleIds) != muscleIds.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }

        userAvoidedMuscleRepository.deleteAllByUserId(input.loginUserId());
        List<UserAvoidedMuscle> avoidedMuscles =
                UpdateAvoidedMusclesMapper.toAvoidedMuscles(input.loginUserId(), muscleIds);
        userAvoidedMuscleRepository.saveAll(avoidedMuscles);
    }
}
