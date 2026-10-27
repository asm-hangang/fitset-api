package com.fitset.admin.social.controller;

import com.fitset.admin.social.usecase.AdminDeleteCommentUseCase;
import com.fitset.admin.social.usecase.AdminDeleteFeedUseCase;
import com.fitset.admin.social.usecase.AdminGetLatestCommentsUseCase;
import com.fitset.admin.social.usecase.AdminGetLatestFeedsUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminContentController {

    private final AdminGetLatestFeedsUseCase adminGetLatestFeedsUseCase;
    private final AdminDeleteFeedUseCase adminDeleteFeedUseCase;
    private final AdminGetLatestCommentsUseCase adminGetLatestCommentsUseCase;
    private final AdminDeleteCommentUseCase adminDeleteCommentUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/feeds")
    public AdminGetLatestFeedsUseCase.Output getFeeds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminGetLatestFeedsUseCase.execute(new AdminGetLatestFeedsUseCase.Input(page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/feeds/{feedId}")
    public void deleteFeed(@PathVariable UUID feedId) {
        adminDeleteFeedUseCase.execute(new AdminDeleteFeedUseCase.Input(feedId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/comments")
    public AdminGetLatestCommentsUseCase.Output getComments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminGetLatestCommentsUseCase.execute(new AdminGetLatestCommentsUseCase.Input(page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/admin/comments/{commentId}")
    public void deleteComment(@PathVariable UUID commentId) {
        adminDeleteCommentUseCase.execute(new AdminDeleteCommentUseCase.Input(commentId));
    }
}
