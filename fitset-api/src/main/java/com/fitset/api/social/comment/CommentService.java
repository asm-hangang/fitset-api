package com.fitset.api.social.comment;

import com.fitset.api.social.comment.dto.CreateCommentRequest;
import com.fitset.api.social.comment.dto.CreateCommentResponse;
import com.fitset.api.social.feed.service.FeedVisibilityService;
import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.CommentCreatedEvent;
import com.fitset.core.domain.social.comment.CommentLikedEvent;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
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
    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedVisibilityService feedVisibilityService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CreateCommentResponse createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedVisibilityService.getVisibleFeed(loginUserId, feedId);

        FeedComment comment = feedCommentRepository.save(request.toComment(feedId, loginUserId));
        eventPublisher.publishEvent(new CommentCreatedEvent(feed, comment));

        return CreateCommentResponse.from(comment);
    }

    @Transactional
    public void deleteComment(UUID loginUserId, UUID feedId, UUID commentId) {
        Feed feed = feedRepository.getById(feedId);
        FeedComment comment = feedCommentRepository.getByIdAndFeedId(commentId, feedId);
        comment.verifyRemovableBy(loginUserId, feed);

        feedCommentLikeRepository.deleteAllByCommentId(commentId);
        notificationRepository.deleteAllByCommentId(commentId);
        feedCommentRepository.delete(comment);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        feedVisibilityService.getVisibleFeed(loginUserId, feedId);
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
