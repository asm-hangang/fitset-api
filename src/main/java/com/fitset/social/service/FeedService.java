package com.fitset.social.service;


import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.notification.domain.Notification;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.social.component.FeedDeleter;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedCommentLike;
import com.fitset.social.domain.FeedLike;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.repository.BlockRepository;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class FeedService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final BlockRepository blockRepository;
    private final UserProfileRepository userProfileRepository;
    private final NotificationRepository notificationRepository;
    private final FeedDeleter feedDeleter;

    public void deleteFeed(UUID feedId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));

        feedDeleter.delete(feed);
    }

    public UUID createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, feed.getUserId()));

        FeedComment comment = feedCommentRepository.save(request.toComment(feedId, loginUserId));
        Notification notification = Notification.comment(feed, comment);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }

        return comment.getId();
    }

    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(commentId, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(loginUserId, feed);

        feedDeleter.delete(comment);
    }

    public void deleteComment(UUID commentId) {
        FeedComment comment = feedCommentRepository.findById(commentId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));

        feedDeleter.delete(comment);
    }

    public void likeFeed(UUID loginUserId, UUID feedId) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, feed.getUserId()));
        if (feedLikeRepository.existsByFeedIdAndUserId(feedId, loginUserId)) {
            return;
        }

        feedLikeRepository.save(new FeedLike(feedId, loginUserId));
        Notification notification = Notification.feedLike(feed, loginUserId);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }

    public void unlikeFeed(UUID loginUserId, UUID feedId) {
        if (!feedRepository.existsById(feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }

        feedLikeRepository.deleteByFeedIdAndUserId(feedId, loginUserId);
    }

    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        verifyProfileExists(loginUserId);
        Feed feed = feedRepository.findById(feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        feed.verifyVisibleTo(loginUserId, blockRepository.existsBetween(loginUserId, feed.getUserId()));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(commentId, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        if (feedCommentLikeRepository.existsByCommentIdAndUserId(commentId, loginUserId)) {
            return;
        }

        feedCommentLikeRepository.save(new FeedCommentLike(comment, loginUserId));
        Notification notification = Notification.commentLike(comment, loginUserId);
        if (!notification.isSelfAction()) {
            notificationRepository.save(notification);
        }
    }

    public void unlikeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        if (feedCommentRepository.findByIdAndFeedId(commentId, feedId).isEmpty()) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        feedCommentLikeRepository.deleteByCommentIdAndUserId(commentId, loginUserId);
    }

    private void verifyProfileExists(UUID userId) {
        if (!userProfileRepository.existsByUserId(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND);
        }
    }
}
