package com.fitset.admin.social.usecase;

import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.admin.social.service.FeedService;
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
        feedService.deleteComment(feedCommentRepository.getById(input.commentId()));
    }
}
