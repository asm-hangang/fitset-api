package com.fitset.api.user.profile;

import com.fitset.api.user.profile.dto.CreateUserProfileRequest;
import com.fitset.api.user.profile.dto.CreateUserProfileResponse;
import com.fitset.api.user.profile.dto.UpdateUserProfileRequest;
import com.fitset.api.user.profile.dto.UserProfileResponse;
import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID loginUserId) {
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        return UserProfileResponse.from(profile);
    }

    @Transactional
    public CreateUserProfileResponse createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        userProfileRepository.verifyMyProfileNotExists(loginUserId);

        bodyWeightHistoryRepository.save(new BodyWeightHistory(loginUserId, request.weight(), Instant.now()));
        UserProfile newProfile = request.toProfile(loginUserId);
        UserProfile profile = userProfileRepository.save(newProfile);

        return CreateUserProfileResponse.from(profile);
    }

    @Transactional
    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        UserProfile profile = userProfileRepository.getMyProfile(loginUserId);

        profile.apply(
                request.nickname(),
                request.profileImageUrl(),
                request.gender(),
                request.birthDate(),
                request.height(),
                request.workoutGoal(),
                request.level());
    }
}
