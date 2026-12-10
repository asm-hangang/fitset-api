package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import com.fitset.core.training.domain.WeeklyStreak;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public SocialProfileResponse getProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = userProfileRepository.getByUserId(userId);
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        List<Instant> workoutStartedAts = workoutRepository.findStartedAtByUserId(userId);
        WeeklyStreak weeklyStreak = WeeklyStreak.of(workoutStartedAts, Instant.now());
        long followingCount = followRepository.countByFollowerId(userId);
        boolean followedByMe = followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId);

        return SocialProfileResponse.of(profile, workoutStartedAts.size(), weeklyStreak, followingCount, followedByMe);
    }

    @Transactional(readOnly = true)
    public UserListResponse getUsers(UUID loginUserId, String nickname, PageQuery pageQuery) {
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameStartingWith(
                nickname.strip(), loginUserId, unreachableUserIds, pageQuery.toPageRequest());
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, userIdsOf(profiles));

        return UserListResponse.of(profiles.getContent(), followedUserIds, profiles.hasNext());
    }

    @Transactional(readOnly = true)
    public UserListResponse getRecommendedUsers(UUID loginUserId, PageQuery pageQuery) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        Set<UUID> excludedUserIds = mergeIds(loginUserId, followeeIds, unreachableUserIds);
        Slice<UserProfile> profiles =
                userProfileRepository.findRecommendedPage(excludedUserIds, pageQuery.toPageRequest());

        return UserListResponse.of(profiles.getContent(), List.of(), profiles.hasNext());
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        userProfileRepository.subtractFollowerCountOfFolloweesOf(userId);

        List<UUID> feedIds = feedRepository.findIdsByUserId(userId);
        List<FeedReactionChangedEvent> withdrawnReactions = withdrawnReactionEventsOf(userId);

        feedCommentLikeRepository.deleteAllInvolvingUser(userId);
        feedCommentRepository.deleteAllInvolvingUser(userId);
        feedLikeRepository.deleteAllInvolvingUser(userId);
        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
        feedRepository.deleteAllByUserId(userId);

        eventPublisher.publishEvent(new FeedChangedEvent(feedIds));
        withdrawnReactions.forEach(eventPublisher::publishEvent);
    }

    private static List<UUID> userIdsOf(Slice<UserProfile> profiles) {
        return profiles.getContent().stream().map(UserProfile::getUserId).toList();
    }

    private static Set<UUID> mergeIds(UUID userId, List<UUID> followeeIds, List<UUID> unreachableUserIds) {
        return Stream.of(List.of(userId), followeeIds, unreachableUserIds)
                .flatMap(List::stream)
                .collect(toUnmodifiableSet());
    }

    private List<FeedReactionChangedEvent> withdrawnReactionEventsOf(UUID userId) {
        return Stream.concat(
                        feedLikeRepository.findFeedIdsLikedBy(userId).stream()
                                .map(feedId -> new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1)),
                        feedCommentRepository.countAllByUserIdGroupByFeedId(userId).stream()
                                .map(count -> new FeedReactionChangedEvent(
                                        count.feedId(), FeedReaction.COMMENT, -count.count())))
                .toList();
    }
}
