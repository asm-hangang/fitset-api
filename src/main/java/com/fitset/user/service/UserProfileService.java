package com.fitset.user.service;

import com.fitset.user.component.UserProfileManager;
import com.fitset.user.component.UserProfileReader;
import com.fitset.user.component.UserProfileValidator;
import com.fitset.user.domain.NewUserProfile;
import com.fitset.user.domain.UserProfile;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileReader userProfileReader;
    private final UserProfileManager userProfileManager;
    private final UserProfileValidator userProfileValidator;

    public UserProfile getProfile(UUID loginUserId) {
        return userProfileReader.read(loginUserId);
    }

    @Transactional
    public UUID createProfile(NewUserProfile newUserProfile) {
        userProfileValidator.verifyNotExists(newUserProfile.userId());

        return userProfileManager.save(newUserProfile);
    }

    @Transactional
    public void updateProfile(UUID loginUserId, NewUserProfile newUserProfile) {
        userProfileManager.update(loginUserId, newUserProfile);
    }
}
