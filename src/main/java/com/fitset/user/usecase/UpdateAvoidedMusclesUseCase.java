package com.fitset.user.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.exercise.repository.MuscleCategoryRepository;
import com.fitset.user.domain.UserAvoidedMuscle;
import com.fitset.user.repository.UserAvoidedMuscleRepository;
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

        Set<UUID> distinctMuscleIds() {
            return Set.copyOf(muscleIds);
        }

        List<UserAvoidedMuscle> toAvoidedMuscles() {
            return distinctMuscleIds().stream().map(muscleId -> new UserAvoidedMuscle(loginUserId, muscleId)).toList();
        }
    }

    public void execute(Input input) {
        if (muscleCategoryRepository.countByIdIn(input.distinctMuscleIds()) != input.distinctMuscleIds().size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }

        userAvoidedMuscleRepository.deleteAllByUserId(input.loginUserId());
        userAvoidedMuscleRepository.saveAll(input.toAvoidedMuscles());
    }
}
