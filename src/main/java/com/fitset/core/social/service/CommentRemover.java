package com.fitset.domain.social.comment;

import com.fitset.domain.social.feed.reaction.FeedReaction;
import com.fitset.domain.social.feed.reaction.FeedReactionChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentRemover {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final ApplicationEventPublisher eventPublisher;

    public void remove(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
