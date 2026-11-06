package com.fitset.domain.social.member;

import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.follow.FollowRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberEventService {

    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FollowRepository followRepository;
    private final BlockRepository blockRepository;
    private final FeedRepository feedRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    @Transactional
    public void deleteAllOf(UserWithdrawnEvent event) {
        UUID userId = event.userId();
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
}
