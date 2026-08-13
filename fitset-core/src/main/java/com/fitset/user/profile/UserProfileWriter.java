package com.fitset.user.profile;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class UserProfileWriter {

    private final UserProfileRepository userProfileRepository;

    public UserProfile append(UserProfile userProfile) {
        return userProfileRepository.save(userProfile);
    }
}
