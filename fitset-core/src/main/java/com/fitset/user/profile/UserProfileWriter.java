package com.fitset.user.profile;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserProfileWriter {

    private final UserProfileRepository userProfileRepository;

    public UserProfile append(UserProfile userProfile) {
        return userProfileRepository.save(userProfile);
    }
}
