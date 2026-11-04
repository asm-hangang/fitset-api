package com.fitset.domain.social.comment;

import com.fitset.domain.notification.NotificationRepository;
import com.fitset.domain.social.feed.reaction.FeedReaction;
import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentWriter {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void delete(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        notificationRepository.deleteAllByCommentId(comment.getId());
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
