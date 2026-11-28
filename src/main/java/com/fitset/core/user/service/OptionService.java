package com.fitset.core.user.service;

import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.user.domain.UserAvoidedMuscle;
import com.fitset.core.user.domain.UserSetting;
import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UpdateAvoidedMusclesRequest;
import com.fitset.core.user.dto.UpdateUserSettingRequest;
import com.fitset.core.user.dto.UserSettingResponse;
import com.fitset.core.user.repository.UserAvoidedMuscleRepository;
import com.fitset.core.user.repository.UserSettingRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OptionService {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final UserSettingRepository userSettingRepository;

    @Transactional(readOnly = true)
    public AvoidedMuscleListResponse getAvoidedMuscles(UUID loginUserId) {
        List<UserAvoidedMuscle> avoidedMuscles = userAvoidedMuscleRepository.findAllByUserId(loginUserId);
        List<UUID> muscleIds =
                avoidedMuscles.stream().map(UserAvoidedMuscle::getMuscleId).toList();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIds);

        return AvoidedMuscleListResponse.from(muscles);
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request) {
        muscleCategoryRepository.verifyAllExistByIdIn(request.distinctMuscleIds());

        userAvoidedMuscleRepository.deleteAllByUserId(loginUserId);
        userAvoidedMuscleRepository.saveAll(request.toAvoidedMuscles(loginUserId));
    }

    @Transactional(readOnly = true)
    public UserSettingResponse getSetting(UUID loginUserId) {
        UserSetting userSetting =
                userSettingRepository.findByUserId(loginUserId).orElseGet(() -> UserSetting.defaultOf(loginUserId));

        return UserSettingResponse.from(userSetting);
    }

    @Transactional
    public void updateSetting(UUID loginUserId, UpdateUserSettingRequest request) {
        UserSetting userSetting = userSettingRepository
                .findByUserId(loginUserId)
                .orElseGet(() -> userSettingRepository.save(UserSetting.defaultOf(loginUserId)));

        userSetting.apply(
                request.restEndNotificationEnabled(),
                request.likeNotificationEnabled(),
                request.commentNotificationEnabled(),
                request.followNotificationEnabled(),
                request.defaultRest());
    }
}
