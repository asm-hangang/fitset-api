package com.fitset.core.social.facade;

import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.core.social.service.MemberService;
import com.fitset.core.training.domain.WeeklyStreak;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class MemberFacade {

    private final MemberService memberService;
    private final ProfileService profileService;
    private final WorkoutService workoutService;

    @Transactional(readOnly = true)
    public SocialProfileResponse getProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = profileService.getByUserId(userId);
        memberService.verifyNotBlockedBetween(loginUserId, userId);

        List<Instant> workoutStartedAts = workoutService.getStartedAtsByUserId(userId);
        WeeklyStreak weeklyStreak = WeeklyStreak.of(workoutStartedAts, Instant.now());

        long followingCount = memberService.countFollowing(userId);
        boolean followedByMe = memberService.isFollowing(loginUserId, userId);

        return SocialProfileResponse.of(profile, workoutStartedAts.size(), weeklyStreak, followingCount, followedByMe);
    }

    @Transactional(readOnly = true)
    public UserListResponse getUsers(UUID loginUserId, String nickname, PageQuery pageQuery) {
        List<UUID> unreachableUserIds = memberService.getUnreachableUserIds(loginUserId);
        Slice<UserProfile> profiles = profileService.findPageByNicknameStartingWith(
                nickname.strip(), loginUserId, unreachableUserIds, pageQuery);
        List<UUID> followedUserIds = memberService.getFollowedUserIds(loginUserId, userIdsOf(profiles));

        return UserListResponse.of(profiles.getContent(), followedUserIds, profiles.hasNext());
    }

    @Transactional(readOnly = true)
    public UserListResponse getRecommendedUsers(UUID loginUserId, PageQuery pageQuery) {
        Set<UUID> excludedUserIds = memberService.getRecommendationExcludedUserIds(loginUserId);
        Slice<UserProfile> profiles = profileService.findRecommendedPage(excludedUserIds, pageQuery);

        return UserListResponse.of(profiles.getContent(), List.of(), profiles.hasNext());
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        profileService.subtractFollowerCountOfFolloweesOf(userId);
        memberService.deleteAllOf(userId);
    }

    private static List<UUID> userIdsOf(Slice<UserProfile> profiles) {
        return profiles.getContent().stream().map(UserProfile::getUserId).toList();
    }
}
