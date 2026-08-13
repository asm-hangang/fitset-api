package com.fitset.user.profile;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileReader userProfileReader;
    private final UserProfileWriter userProfileWriter;

    public UserProfileResponse getProfile(UUID userId) {
        return UserProfileResponse.from(userProfileReader.read(userId));
    }

    @Transactional
    public UserProfileResponse createProfile(UUID userId, UserProfileRequest request) {
        userProfileReader.verifyNotExists(userId);

        UserProfile profile = UserProfile.create(userId, request.nickname(), request.profileImageUrl(),
                request.gender(), request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());

        return UserProfileResponse.from(userProfileWriter.append(profile));
    }

    @Transactional
    public UserProfileResponse replaceProfile(UUID userId, UserProfileRequest request) {
        UserProfile profile = userProfileReader.read(userId);

        profile.replaceSnapshot(request.nickname(), request.profileImageUrl(), request.gender(),
                request.birthDate(), request.heightCm(), request.workoutGoal(), request.level());

        return UserProfileResponse.from(profile);
    }
}
