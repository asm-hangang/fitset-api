package com.fitset.core.user.facade;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.core.user.dto.UpdateUserSettingRequest;
import com.fitset.core.user.dto.UserSettingResponse;
import com.fitset.core.user.service.OptionService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OptionFacade {

    private final OptionService optionService;
    private final ExerciseService exerciseService;

    @Transactional(readOnly = true)
    public AvoidedMuscleListResponse getAvoidedMuscles(UUID loginUserId) {
        List<UUID> muscleIds = optionService.getAvoidedMuscleIds(loginUserId);
        List<MuscleCategory> muscles = exerciseService.getMusclesByIds(muscleIds);

        return AvoidedMuscleListResponse.from(muscles);
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request) {
        exerciseService.verifyAllMusclesExist(request.distinctMuscleIds());

        optionService.replaceAvoidedMuscles(loginUserId, request);
    }

    @Transactional(readOnly = true)
    public UserSettingResponse getSetting(UUID loginUserId) {
        return optionService.getSetting(loginUserId);
    }

    @Transactional
    public void updateSetting(UUID loginUserId, UpdateUserSettingRequest request) {
        optionService.updateSetting(loginUserId, request);
    }
}
