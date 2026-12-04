package com.fitset.core.user.service;

import com.fitset.core.user.domain.UserAvoidedMuscle;
import com.fitset.core.user.domain.UserSetting;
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
    private final UserSettingRepository userSettingRepository;

    @Transactional(readOnly = true)
    public List<UUID> getAvoidedMuscleIds(UUID loginUserId) {
        return userAvoidedMuscleRepository.findAllByUserId(loginUserId).stream()
                .map(UserAvoidedMuscle::getMuscleId)
                .toList();
    }

    @Transactional
    public void replaceAvoidedMuscles(UUID loginUserId, UpdateAvoidedMusclesRequest request) {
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

        userSetting.apply(
                request.restEndNotificationEnabled(),
                request.likeNotificationEnabled(),
                request.commentNotificationEnabled(),
                request.followNotificationEnabled(),
                request.defaultRest());
    }
}
