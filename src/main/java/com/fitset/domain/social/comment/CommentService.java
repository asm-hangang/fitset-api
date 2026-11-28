package com.fitset.domain.social.comment;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.dto.CommentListResponse;
import com.fitset.api.dto.CreateCommentRequest;
import com.fitset.api.dto.CreateCommentResponse;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.reaction.FeedReaction;
import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.FeedRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final CommentRemover commentRemover;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public CommentListResponse getComments(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        List<FeedComment> comments = feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(
                feedId, unreachableUserIds);
        Set<UUID> commenterIds = comments.stream().map(FeedComment::getUserId).collect(toUnmodifiableSet());
        List<UserProfile> commenters = userProfileRepository.findAllByUserIdIn(commenterIds);
        CommentLikeCounts likeCounts = feedCommentLikeRepository.countAllByFeedId(feedId);
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feedId, loginUserId);

        return CommentListResponse.of(comments, commenters, likeCounts, likedCommentIds);
    }

    @Transactional
    public CreateCommentResponse createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        FeedComment comment = feedCommentRepository.save(request.toComment(feedId, loginUserId));
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));
        eventPublisher.publishEvent(new FeedReactionChangedEvent(feedId, FeedReaction.COMMENT, 1));

        return CreateCommentResponse.from(comment);
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.getById(feedId);
        FeedComment comment = feedCommentRepository.getByIdAndFeedId(commentId, feedId);
        comment.verifyRemovableBy(loginUserId, feed);

        commentRemover.remove(comment);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
        FeedComment comment = feedCommentRepository.getByIdAndFeedId(commentId, feedId);

        if (feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, loginUserId)) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, loginUserId));
        eventPublisher.publishEvent(new CommentLikedEvent(comment, loginUserId));
    }

    @Transactional
    public void unlikeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        feedCommentRepository.verifyExistsByIdAndFeedId(commentId, feedId);

        feedCommentLikeRepository.deleteByCommentIdAndUserId(commentId, loginUserId);
    }
}
