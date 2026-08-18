package com.fitset.user.implement;

import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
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
