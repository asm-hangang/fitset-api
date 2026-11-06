package com.fitset.domain.social.comment;

import com.fitset.api.dto.CreateCommentRequest;
import com.fitset.api.dto.CreateCommentResponse;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.social.feed.service.FeedReader;
import com.fitset.domain.user.profile.UserProfileRepository;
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
    private final UserProfileRepository userProfileRepository;
    private final FeedReader feedReader;
    private final CommentWriter commentWriter;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CreateCommentResponse createComment(UUID loginUserId, UUID feedId, CreateCommentRequest request) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        Feed feed = feedReader.readVisible(loginUserId, feedId);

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

        commentWriter.delete(comment);
    }

    @Transactional
    public void likeComment(UUID loginUserId, UUID feedId, UUID commentId) {
        userProfileRepository.verifyMyProfileExists(loginUserId);
        feedReader.readVisible(loginUserId, feedId);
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
