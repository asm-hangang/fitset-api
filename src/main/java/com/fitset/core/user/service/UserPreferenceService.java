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
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserPreferenceService {

    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    @Transactional(readOnly = true)
    public AvoidedMuscleListResponse getAvoidedMuscles(UUID loginUserId) {
        List<UUID> muscleIds = userAvoidedMuscleRepository.findAllByUserId(loginUserId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIds);

        return AvoidedMuscleListResponse.from(muscles);
    }

    @Transactional
    public void updateAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request) {
        verifyMuscleCategoryIds(request.distinctMuscleIds());

        userAvoidedMuscleRepository.deleteAllByUserId(loginUserId);
        userAvoidedMuscleRepository.saveAll(request.toAvoidedMuscles(loginUserId));
    }

    @Transactional(readOnly = true)
    public UserSettingResponse getSetting(UUID loginUserId) {
        return UserSettingResponse.from(getUserSettingOrDefault(loginUserId));
    }

    @Transactional(readOnly = true)
    public UserSetting getUserSettingOrDefault(UUID userId) {
        return userSettingRepository.findByUserId(userId).orElseGet(() -> UserSetting.defaultOf(userId));
    }

    @Transactional
    public void updateSetting(UUID loginUserId, UpdateUserSettingRequest request) {
        UserSetting userSetting = userSettingRepository
                .findByUserId(loginUserId)
                .orElseGet(() -> userSettingRepository.save(UserSetting.defaultOf(loginUserId)));

        userSetting.updatePreferences(
                request.restEndNotificationEnabled(),
                request.likeNotificationEnabled(),
                request.commentNotificationEnabled(),
                request.followNotificationEnabled(),
                request.defaultRest());
    }

    private void verifyMuscleCategoryIds(Set<UUID> ids) {
        if (muscleCategoryRepository.countByIdIn(ids) != ids.size()) {
            throw new FitsetClientErrorException(ClientErrorCode.MUSCLE_NOT_FOUND);
        }
    }
}
