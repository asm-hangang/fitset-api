package com.fitset.admin.social.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.service.FeedService;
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
