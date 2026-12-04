package com.fitset.admin.user.facade;

import com.fitset.admin.user.dto.UserDetailResponse;
import com.fitset.admin.user.dto.UserListResponse;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.social.service.FollowService;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminUserFacade {

    private final AccountService accountService;
    private final ProfileService profileService;
    private final WorkoutService workoutService;
    private final FeedService feedService;
    private final FollowService followService;
    private final ReportService reportService;

    @Transactional(readOnly = true)
    public UserListResponse getUsers(@Nullable String keyword, PageQuery pageQuery) {
        Slice<SocialUser> users = accountService.getUserPage(keyword, pageQuery);
        List<UserProfile> profiles = profileService.getProfilesByUserIds(userIdsOf(users));

        return UserListResponse.of(users, profiles);
    }

    @Transactional(readOnly = true)
    public UserDetailResponse getUser(UUID userId) {
        SocialUser user = accountService.getById(userId);
        @Nullable UserProfile profile = profileService.findByUserId(userId);

        long workoutCount = workoutService.countByUserId(userId);
        long feedCount = feedService.countByUserId(userId);
        long followerCount = followService.countFollowers(userId);
        long followingCount = followService.countFollowing(userId);
        long reportedCount = reportService.countByTargetUserId(userId);

        return UserDetailResponse.of(
                user, profile, workoutCount, feedCount, followerCount, followingCount, reportedCount);
    }

    private static List<UUID> userIdsOf(Slice<SocialUser> users) {
        return users.getContent().stream().map(SocialUser::getId).toList();
    }
}
