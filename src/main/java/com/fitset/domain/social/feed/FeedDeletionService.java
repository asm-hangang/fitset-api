package com.fitset.domain.social.feed;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedDeletionService {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void deleteFeed(Feed feed) {
        notificationRepository.deleteAllByFeedId(feed.getId());
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    public void deleteComment(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        notificationRepository.deleteAllByCommentId(comment.getId());
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
