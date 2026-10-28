package com.fitset.admin.social.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminDeleteCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedDeletionService feedDeletionService;

    public record Input(
            UUID commentId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        FeedComment comment = feedCommentRepository.getById(input.commentId());
        feedDeletionService.deleteComment(comment);
    }
}
