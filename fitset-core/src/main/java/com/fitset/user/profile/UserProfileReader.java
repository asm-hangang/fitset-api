package com.fitset.user.profile;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserProfileReader {

    private final UserProfileRepository userProfileRepository;

    public UserProfile read(UUID userId) {
        return userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROFILE_NOT_FOUND));
    }

    public boolean exists(UUID userId) {
        return userProfileRepository.existsByUserId(userId);
    }

    public void verifyNotExists(UUID userId) {
        if (userProfileRepository.existsByUserId(userId)) {
            throw new BusinessException(ErrorCode.PROFILE_ALREADY_EXISTS);
        }
    }
}
