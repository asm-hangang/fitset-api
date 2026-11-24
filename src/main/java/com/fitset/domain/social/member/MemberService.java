package com.fitset.domain.social.member;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.SocialProfileResponse;
import com.fitset.api.dto.UserListResponse;
import com.fitset.domain.social.block.Block;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.training.workout.domain.WeeklyStreak;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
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
    private final WorkoutRepository workoutRepository;
    private final UserProfileRepository userProfileRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public SocialProfileResponse getProfile(UUID loginUserId, UUID userId) {
        UserProfile profile = userProfileRepository.getByUserId(userId);
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);

        List<Instant> workoutStartedAts = workoutRepository.findStartedAtByUserId(userId);
        WeeklyStreak weeklyStreak = WeeklyStreak.of(workoutStartedAts, Instant.now());

        long followingCount = followRepository.countByFollowerId(userId);
        boolean followedByMe = followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId);

        return SocialProfileResponse.of(
                profile, workoutStartedAts.size(), weeklyStreak, followingCount, followedByMe);
    }

    @Transactional(readOnly = true)
    public UserListResponse getUsers(UUID loginUserId, String nickname, PageQuery pageQuery) {
        List<UUID> unreachableUserIds = unreachableUserIdsOf(loginUserId);
        Slice<UserProfile> profiles = userProfileRepository.findPageByNicknameStartingWith(
                nickname.strip(), loginUserId, unreachableUserIds, pageQuery.toPageRequest());

        List<UUID> userIds = profiles.getContent().stream().map(UserProfile::getUserId).toList();
        List<UUID> followedUserIds = followRepository.findFolloweeIdsFollowedBy(loginUserId, userIds);

        return UserListResponse.of(profiles.getContent(), followedUserIds, profiles.hasNext());
    }

    @Transactional(readOnly = true)
    public UserListResponse getRecommendedUsers(UUID loginUserId, PageQuery pageQuery) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> unreachableUserIds = unreachableUserIdsOf(loginUserId);
        Set<UUID> excludedUserIds = Stream.of(List.of(loginUserId), followeeIds, unreachableUserIds)
                .flatMap(List::stream)
                .collect(toUnmodifiableSet());

        Slice<UserProfile> profiles = userProfileRepository.findRecommendedPage(excludedUserIds, pageQuery.toPageRequest());

        return UserListResponse.of(profiles.getContent(), List.of(), profiles.hasNext());
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
        List<UUID> feedIds = feedRepository.findIdsByUserId(userId);
        List<FeedReactionChangedEvent> withdrawnReactions = Stream.concat(
                        feedLikeRepository.findFeedIdsLikedBy(userId).stream()
                                .map(feedId -> new FeedReactionChangedEvent(feedId, FeedReaction.LIKE, -1)),
                        feedCommentRepository.countAllByUserIdGroupByFeedId(userId).stream()
                                .map(count -> new FeedReactionChangedEvent(count.feedId(), FeedReaction.COMMENT, -count.count())))
                .toList();

        feedCommentLikeRepository.deleteAllInvolvingUser(userId);
        feedCommentRepository.deleteAllInvolvingUser(userId);
        feedLikeRepository.deleteAllInvolvingUser(userId);
        userProfileRepository.subtractFollowerCountOfFolloweesOf(userId);
        followRepository.deleteAllInvolvingUser(userId);
        blockRepository.deleteAllInvolvingUser(userId);
        feedRepository.deleteAllByUserId(userId);

        eventPublisher.publishEvent(new FeedChangedEvent(feedIds));
        withdrawnReactions.forEach(eventPublisher::publishEvent);
    }

    private List<UUID> unreachableUserIdsOf(UUID loginUserId) {
        List<Block> blocks = blockRepository.findAllByBlockerIdOrBlockedId(loginUserId, loginUserId);

        return blocks.stream().map(block -> block.counterpartOf(loginUserId)).toList();
    }
}
