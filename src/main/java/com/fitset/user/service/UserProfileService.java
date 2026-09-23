package com.fitset.user.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.UpdateUserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserProfileRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public UserProfileResponse getProfile(UUID loginUserId) {
        return UserProfileResponse.of(readProfile(loginUserId));
    }

    @Transactional
    public UUID createProfile(UUID loginUserId, CreateUserProfileRequest request) {
        if (userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_ALREADY_EXISTS);
        }

        bodyWeightHistoryRepository.save(request.toBodyWeightHistory(loginUserId, Instant.now()));

        return userProfileRepository.save(request.toUserProfile(loginUserId)).getId();
    }

    @Transactional
    public void updateProfile(UUID loginUserId, UpdateUserProfileRequest request) {
        request.applyTo(readProfile(loginUserId));
    }

    private UserProfile readProfile(UUID loginUserId) {
        return userProfileRepository.findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }
}
