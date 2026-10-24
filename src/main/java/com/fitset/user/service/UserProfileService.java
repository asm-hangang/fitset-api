package com.fitset.user.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.admin.dto.AdminUserDetailResponse;
import com.fitset.admin.dto.AdminUserSummaryResponse;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.UserRepository;
import com.fitset.report.repository.ReportRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.repository.FollowRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.dto.CreateUserProfileRequest;
import com.fitset.user.dto.UpdateUserProfileRequest;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserRepository userRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final ReportRepository reportRepository;

    public UserProfileResponse getProfile(UUID loginUserId) {
        return UserProfileResponse.of(readProfile(loginUserId));
    }

    public void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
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

    public PaginationResponse<AdminUserSummaryResponse> getUsers(String keyword, int page, int limit) {
        Slice<AdminUserSummaryResponse> found =
                userRepository.findPageByKeyword(keyword, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(found.getContent(), found.hasNext());
    }

    public AdminUserDetailResponse getUser(UUID userId) {
        SocialUser user = userRepository.findById(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));

        return AdminUserDetailResponse.of(
                user,
                userProfileRepository.findByUserId(userId),
                workoutRepository.countByUserIdAndDeletedAtIsNull(userId),
                feedRepository.countByUserId(userId),
                followRepository.countByFolloweeId(userId),
                followRepository.countByFollowerId(userId),
                reportRepository.countByTargetUserId(userId));
    }

    private UserProfile readProfile(UUID loginUserId) {
        return userProfileRepository.findByUserId(loginUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND));
    }
}
