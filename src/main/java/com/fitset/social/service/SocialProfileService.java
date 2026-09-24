package com.fitset.social.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.dto.SocialProfileResponse;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SocialProfileService {

    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final WorkoutRepository workoutRepository;

    public SocialProfileResponse getProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
        if (blockRepository.existsBetween(loginUserId, userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND);
        }

        return SocialProfileResponse.of(
                profile,
                workoutRepository.findStartedAtByUserId(userId),
                Instant.now(),
                followRepository.countByFolloweeId(userId),
                followRepository.countByFollowerId(userId),
                followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId));
    }
}
