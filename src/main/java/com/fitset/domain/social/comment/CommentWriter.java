package com.fitset.domain.social.comment;

import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentWriter {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void delete(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
