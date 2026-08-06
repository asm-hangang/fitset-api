package com.fitset.user.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.dto.UserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;

    public UserProfileResponse getProfile(UUID userId) {
        return UserProfileResponse.from(findByUserId(userId));
    }

    @Transactional
    public UserProfileResponse createProfile(UUID userId, UserProfileRequest request) {
        if (userProfileRepository.existsByUserId(userId)) {
            throw new BusinessException(ErrorCode.PROFILE_ALREADY_EXISTS);
        }
        UserProfile profile = UserProfile.create(userId, request.nickname(), request.profileImageUrl(),
                request.gender(), request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());
        return UserProfileResponse.from(userProfileRepository.save(profile));
    }

    @Transactional
    public UserProfileResponse replaceProfile(UUID userId, UserProfileRequest request) {
        UserProfile profile = findByUserId(userId);
        profile.replaceSnapshot(request.nickname(), request.profileImageUrl(), request.gender(),
                request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());
        return UserProfileResponse.from(profile);
    }

    // 다른 도메인이 프로필 원본을 필요로 할 때 쓰는 내부 조회. 응답 DTO가 아닌 엔티티를 반환한다.
    public UserProfile getProfileEntity(UUID userId) {
        return findByUserId(userId);
    }

    public boolean existsByUserId(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    private UserProfile findByUserId(UUID userId) {
        return userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
    }
}
