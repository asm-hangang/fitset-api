package com.fitset.domain.user;

import com.fitset.admin.dto.UserDetailResponse;
import com.fitset.admin.dto.UserListResponse;
import com.fitset.domain.auth.account.SocialUser;
import com.fitset.domain.auth.account.UserRepository;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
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
    public UserListResponse getUsers(@Nullable String keyword, int page, int limit) {
        Slice<SocialUser> users = userRepository.findPageByKeyword(keyword, getPageRequest(page, limit));
        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIdsOf(users));

        return UserListResponse.of(users, profiles);
    }

    @Transactional(readOnly = true)
    public UserDetailResponse getUser(UUID userId) {
        SocialUser user = userRepository.getById(userId);
        @Nullable UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);

        long workoutCount = workoutRepository.countByUserIdAndDeletedAtIsNull(userId);
        long feedCount = feedRepository.countByUserId(userId);
        long followerCount = followRepository.countByFolloweeId(userId);
        long followingCount = followRepository.countByFollowerId(userId);
        long reportedCount = reportRepository.countByTargetUserId(userId);

        return UserDetailResponse.of(
                user,
                profile,
                workoutCount,
                feedCount,
                followerCount,
                followingCount,
                reportedCount);
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> userIdsOf(Slice<SocialUser> users) {
        return users.getContent().stream().map(SocialUser::getId).toList();
    }
}
