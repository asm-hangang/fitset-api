package com.fitset.api.social.comment;

import com.fitset.core.domain.notification.NotificationRepository;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteCommentUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final NotificationRepository notificationRepository;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            UUID commentId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        Feed feed = feedRepository.getById(input.feedId());
        FeedComment comment = feedCommentRepository.getByIdAndFeedId(input.commentId(), input.feedId());
        comment.verifyRemovableBy(input.loginUserId(), feed);

        feedCommentLikeRepository.deleteAllByCommentId(input.commentId());
        notificationRepository.deleteAllByCommentId(input.commentId());
        feedCommentRepository.delete(comment);
    }
}
