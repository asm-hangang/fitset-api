package com.fitset.core.social.service;

import com.fitset.core.social.domain.CommentLikeCounts;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedComments;
import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentRequest;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.core.social.event.CommentCreatedEvent;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.CommentLikedEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.BlockRepository;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public @Nullable FeedComment findById(UUID commentId) {
        return feedCommentRepository.findById(commentId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<FeedComment> getVisibleComments(UUID feedId, UUID loginUserId) {
        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);

        return feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feedId, unreachableUserIds);
    }

    @Transactional(readOnly = true)
    public CommentLikeCounts getCommentLikeCounts(UUID feedId) {
        return new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(feedId));
    }

    @Transactional(readOnly = true)
    public List<UUID> getLikedCommentIds(UUID feedId, UUID loginUserId) {
        return feedCommentLikeRepository.findCommentIdsLikedBy(feedId, loginUserId);
    }

    @Transactional(readOnly = true)
    public CommentListResponse getComments(UUID loginUserId, UUID feedId) {
        Feed feed = requireFeed(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        List<UUID> unreachableUserIds = blockRepository.findUnreachableUserIds(loginUserId);
        List<FeedComment> comments =
                feedCommentRepository.findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(feedId, unreachableUserIds);
        List<UserProfile> commenters = userProfileRepository.findAllByUserIdIn(new FeedComments(comments).authorIds());
        CommentLikeCounts likeCounts = new CommentLikeCounts(feedCommentLikeRepository.countAllByFeedId(feedId));
        List<UUID> likedCommentIds = feedCommentLikeRepository.findCommentIdsLikedBy(feedId, loginUserId);

        return CommentListResponse.of(comments, commenters, likeCounts, likedCommentIds);
    }

    @Transactional
    public CreateCommentResponse createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        verifyMyProfileExists(loginUserId);

        Feed feed = requireFeed(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());

        FeedComment comment = feedCommentRepository.save(feed.commentBy(loginUserId, blocked, request.content()));
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));
        eventPublisher.publishEvent(FeedReactionChangedEvent.commented(feedId));

        return CreateCommentResponse.from(comment);
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = requireFeed(feedId);
        FeedComment comment = requireFeedComment(commentId, feedId);
        comment.verifyRemovableBy(loginUserId, feed);

        removeComment(comment);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        verifyMyProfileExists(loginUserId);

        Feed feed = requireFeed(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);
        FeedComment comment = requireVisibleComment(commentId, feedId, loginUserId);

        if (feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, loginUserId)) {
            return;
        }

        feedCommentLikeRepository.save(comment.likeBy(loginUserId));
        eventPublisher.publishEvent(new CommentLikedEvent(comment, loginUserId));
    }

    @Transactional
    public void unlikeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        verifyCommentExists(commentId, feedId);

        feedCommentLikeRepository.deleteByCommentIdAndUserId(commentId, loginUserId);
    }

    @Transactional
    public void deleteReportedComment(UUID commentId) {
        feedCommentRepository.findById(commentId).ifPresent(this::removeComment);
    }

    @Transactional
    public void removeComment(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(FeedReactionChangedEvent.commentsRemoved(comment.getFeedId(), 1));
    }

    private void verifyMyProfileExists(UUID loginUserId) {
        if (!userProfileRepository.existsByUserId(loginUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }

    private Feed requireFeed(UUID id) {
        return feedRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private FeedComment requireVisibleComment(UUID commentId, UUID feedId, UUID viewerId) {
        FeedComment comment = requireFeedComment(commentId, feedId);
        if (blockRepository.existsBetween(viewerId, comment.getUserId())) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        return comment;
    }

    private FeedComment requireFeedComment(UUID id, UUID feedId) {
        return feedCommentRepository
                .findByIdAndFeedId(id, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }

    private void verifyCommentExists(UUID id, UUID feedId) {
        if (!feedCommentRepository.existsByIdAndFeedId(id, feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }
    }
}
