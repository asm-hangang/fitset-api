package com.fitset.domain.social.member;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.SocialProfileResponse;
import com.fitset.api.dto.UserListResponse;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.social.follow.FollowerCounts;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.domain.workout.WeeklyStreak;
import com.fitset.domain.workout.WorkoutRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final FollowRepository followRepository;
    private final WorkoutRepository workoutRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserReachabilityService userReachabilityService;

    @Transactional(readOnly = true)
    public SocialProfileResponse getProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = userReachabilityService.getReachableProfile(loginUserId, userId);

        List<Instant> workoutStartedAts = workoutRepository.findStartedAtByUserId(userId);
        WeeklyStreak weeklyStreak = WeeklyStreak.of(workoutStartedAts, Instant.now());

        long followerCount = followRepository.countByFolloweeId(userId);
        long followingCount = followRepository.countByFollowerId(userId);
        boolean followedByMe = followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId);

        return SocialProfileResponse.of(
                profile, workoutStartedAts.size(), weeklyStreak, followerCount, followingCount, followedByMe);
    }

    @Transactional(readOnly = true)
    public UserListResponse getUsers(UUID loginUserId, String nickname, int page, int limit) {
        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameContaining(
                nickname.strip(), loginUserId, unreachableUserIds, getPageRequest(page, limit));

        List<UUID> userIds = userIdsOf(profiles);
        FollowerCounts followerCounts = followRepository.countFollowersByUserIdIn(userIds);
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, userIds);

        return UserListResponse.of(userIds, profiles.getContent(), followerCounts, followedUserIds, profiles.hasNext());
    }

    @Transactional(readOnly = true)
    public UserListResponse getRecommendedUsers(UUID loginUserId, int page, int limit) {
        Set<UUID> excludedUserIds = excludedUserIdsOf(loginUserId);
        Slice<UUID> userIds = followRepository.findRecommendedUserIds(excludedUserIds, getPageRequest(page, limit));

        List<UserProfile> profiles = userProfileRepository.findAllByUserIdIn(userIds.getContent());
        FollowerCounts followerCounts = followRepository.countFollowersByUserIdIn(userIds.getContent());

        return UserListResponse.of(userIds.getContent(), profiles, followerCounts, List.of(), userIds.hasNext());
    }

    private static PageRequest getPageRequest(int page, int limit) {
        return PageQuery.of(page, limit).toPageRequest();
    }

    private List<UUID> userIdsOf(Slice<UserProfile> profiles) {
        return profiles.getContent().stream().map(UserProfile::getUserId).toList();
    }

    private Set<UUID> excludedUserIdsOf(UUID loginUserId) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(loginUserId);
        return Stream.of(List.of(loginUserId), followeeIds, unreachableUserIds)
                .flatMap(List::stream)
                .collect(toUnmodifiableSet());
    }
}
