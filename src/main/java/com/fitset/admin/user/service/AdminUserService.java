package com.fitset.admin.user.service;

import com.fitset.admin.user.dto.UserDetailResponse;
import com.fitset.admin.user.dto.UserListResponse;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final FeedRepository feedRepository;
    private final FollowRepository followRepository;
    private final ReportRepository reportRepository;

    @Transactional(readOnly = true)
    public UserListResponse getUsers(@Nullable String keyword, PageQuery pageQuery) {
        Slice<SocialUser> users = userRepository.findPageByKeyword(keyword, pageQuery.toPageRequest());
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIdsOf(users));

        return UserListResponse.of(users, profiles);
    }

    @Transactional(readOnly = true)
    public UserDetailResponse getUser(UUID userId) {
        SocialUser user = requireUser(userId);
        @Nullable
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        long workoutCount = workoutRepository.countByUserIdAndDeletedAtIsNull(userId);
        long feedCount = feedRepository.countByUserId(userId);
        long followerCount = followRepository.countByFolloweeId(userId);
        long followingCount = followRepository.countByFollowerId(userId);
        long reportedCount = reportRepository.countByTargetUserId(userId);

        return UserDetailResponse.of(
                user, profile, workoutCount, feedCount, followerCount, followingCount, reportedCount);
    }

    private static List<UUID> userIdsOf(Slice<SocialUser> users) {
        return users.getContent().stream().map(SocialUser::getId).toList();
    }

    private SocialUser requireUser(UUID id) {
        return userRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }
}
