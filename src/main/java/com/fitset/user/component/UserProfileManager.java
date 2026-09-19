package com.fitset.user.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.entity.UserProfileEntity;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserProfileManager {

    private final UserProfileRepository userProfileRepository;

    public UUID save(NewUserProfile newUserProfile) {
        UserProfileEntity entity = userProfileRepository.save(new UserProfileEntity(
                newUserProfile.userId(), newUserProfile.nickname(), newUserProfile.profileImageUrl(),
                newUserProfile.gender(), newUserProfile.birthDate(), newUserProfile.height(),
                newUserProfile.workoutGoal(), newUserProfile.level()));

        return entity.getId();
    }

    public void update(UUID userId, NewUserProfile newUserProfile) {
        UserProfileEntity entity = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
        entity.apply(newUserProfile.nickname(), newUserProfile.profileImageUrl(), newUserProfile.gender(),
                newUserProfile.birthDate(), newUserProfile.height(), newUserProfile.workoutGoal(),
                newUserProfile.level());
    }
}
