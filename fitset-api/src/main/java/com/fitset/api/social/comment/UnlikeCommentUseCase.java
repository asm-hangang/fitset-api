package com.fitset.api.social.comment;

import com.fitset.core.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UnlikeCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            UUID commentId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        feedCommentRepository.verifyExistsByIdAndFeedId(input.commentId(), input.feedId());

        feedCommentLikeRepository.deleteByCommentIdAndUserId(input.commentId(), input.loginUserId());
    }
}
