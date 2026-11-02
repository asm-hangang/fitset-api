package com.fitset.domain.user.option;

import com.fitset.api.dto.AvoidedMuscleListResponse;
import com.fitset.api.dto.UpdateAvoidedMusclesRequest;
import com.fitset.api.dto.UpdateUserSettingRequest;
import com.fitset.api.dto.UserSettingResponse;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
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
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByIdIn(muscleIdsOf(avoidedMuscles));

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
        UserSetting userSetting = userSettingRepository.findByUserId(loginUserId)
                .orElseGet(() -> UserSetting.defaultOf(loginUserId));

        return UserSettingResponse.from(userSetting);
    }

    @Transactional
    public void updateSetting(UUID loginUserId, UpdateUserSettingRequest request) {
        UserSetting userSetting = userSettingRepository.findByUserId(loginUserId)
                .orElseGet(() -> userSettingRepository.save(UserSetting.defaultOf(loginUserId)));

        userSetting.apply(
                request.restEndNotificationEnabled(),
                request.likeNotificationEnabled(),
                request.commentNotificationEnabled(),
                request.followNotificationEnabled(),
                request.defaultRest());
    }

    private List<UUID> muscleIdsOf(List<UserAvoidedMuscle> avoidedMuscles) {
        return avoidedMuscles.stream().map(UserAvoidedMuscle::getMuscleId).toList();
    }
}
