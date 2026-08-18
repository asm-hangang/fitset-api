package com.fitset.user.service;

import com.fitset.user.domain.UserProfile;
import com.fitset.user.dto.UserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.implement.UserProfileReader;
import com.fitset.user.implement.UserProfileValidator;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileReader userProfileReader;
    private final UserProfileRepository userProfileRepository;
    private final UserProfileValidator userProfileValidator;

    public UserProfileResponse getProfile(UUID userId) {
        return UserProfileResponse.from(userProfileReader.read(userId));
    }

    @Transactional
    public UserProfileResponse createProfile(UUID userId, UserProfileRequest request) {
        userProfileValidator.verifyNotExists(userId);

        UserProfile profile = newProfile(userId, request);

        return UserProfileResponse.from(userProfileRepository.save(profile));
    }

    @Transactional
    public UserProfileResponse replaceProfile(UUID userId, UserProfileRequest request) {
        UserProfile profile = userProfileReader.read(userId);

        replaceSnapshot(profile, request);

        return UserProfileResponse.from(profile);
    }

    private UserProfile newProfile(UUID userId, UserProfileRequest request) {
        return UserProfile.create(userId, request.nickname(), request.profileImageUrl(), request.gender(),
                request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());
    }

    private void replaceSnapshot(UserProfile profile, UserProfileRequest request) {
        profile.replaceSnapshot(request.nickname(), request.profileImageUrl(), request.gender(),
                request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());
    }
}
