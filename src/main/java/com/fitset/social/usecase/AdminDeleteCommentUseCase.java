package com.fitset.social.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.service.FeedService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminDeleteCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedService feedService;

    public record Input(
            UUID commentId
    ) {
    }

    public void execute(Input input) {
        feedService.deleteComment(feedCommentRepository.findById(input.commentId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND)));
    }
}
