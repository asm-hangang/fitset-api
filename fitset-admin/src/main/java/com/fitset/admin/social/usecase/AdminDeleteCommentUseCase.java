package com.fitset.admin.social.usecase;

import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class AdminDeleteCommentUseCase {

    private final FeedCommentRepository feedCommentRepository;
    private final FeedDeletionService feedDeletionService;

    public record Input(
            UUID commentId
    ) {
    }

    public void execute(Input input) {
        feedDeletionService.deleteComment(feedCommentRepository.getById(input.commentId()));
    }
}
