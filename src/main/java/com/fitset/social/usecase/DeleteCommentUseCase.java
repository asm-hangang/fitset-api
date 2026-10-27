package com.fitset.social.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.social.service.FeedService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteCommentUseCase {

    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedService feedService;

    public record Input(
            UUID loginUserId,
            UUID feedId,
            UUID commentId
    ) {
    }

    public void execute(Input input) {
        Feed feed = feedRepository.findById(input.feedId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
        FeedComment comment = feedCommentRepository.findByIdAndFeedId(input.commentId(), input.feedId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
        comment.verifyRemovableBy(input.loginUserId(), feed);

        feedService.deleteComment(comment);
    }
}
