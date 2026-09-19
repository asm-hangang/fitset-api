package com.fitset.user.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.entity.UserProfileEntity;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserProfileReader {

    private final UserProfileRepository userProfileRepository;

    public UserProfile read(UUID userId) {
        return userProfileRepository.findByUserId(userId)
                .map(this::toUserProfile)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
    }

    // 로그인 응답이 온보딩 완료 여부를 이걸로 판단한다.
    public boolean exists(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    private UserProfile toUserProfile(UserProfileEntity entity) {
        return new UserProfile(entity.getId(), entity.getUserId(), entity.getNickname(),
                entity.getProfileImageUrl(), entity.getGender(), entity.getBirthDate(),
                entity.getHeight(), entity.getWorkoutGoal(), entity.getLevel());
    }
}
