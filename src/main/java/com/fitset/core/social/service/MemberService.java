package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.repository.FollowRepository;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public void verifyNotBlockedBetween(UUID loginUserId, UUID userId) {
        blockRepository.verifyNotBlockedBetween(loginUserId, userId);
    }

    @Transactional(readOnly = true)
    public long countFollowing(UUID userId) {
        return followRepository.countByFollowerId(userId);
    }

    @Transactional(readOnly = true)
    public boolean isFollowing(UUID loginUserId, UUID userId) {
        return followRepository.existsByFollowerIdAndFolloweeId(loginUserId, userId);
    }

    @Transactional(readOnly = true)
    public List<UUID> getUnreachableUserIds(UUID loginUserId) {
        return blockRepository.findUnreachableUserIds(loginUserId);
    }

    @Transactional(readOnly = true)
    public List<UUID> getFollowedUserIds(UUID loginUserId, Collection<UUID> userIds) {
        return followRepository.findFolloweeIdsFollowedBy(loginUserId, userIds);
    }

    @Transactional(readOnly = true)
    public Set<UUID> getRecommendationExcludedUserIds(UUID loginUserId) {
        List<UUID> followeeIds = followRepository.findFolloweeIdsByFollowerId(loginUserId);
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);

        return mergeIds(loginUserId, followeeIds, unreachableUserIds);
    }

    @Transactional
    public void deleteAllOf(UUID userId) {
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
