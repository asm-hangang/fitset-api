package com.fitset.core.social.controller;

import com.fitset.core.social.dto.CommentListResponse;
import com.fitset.core.social.dto.CreateCommentRequest;
import com.fitset.core.social.dto.CreateCommentResponse;
import com.fitset.core.social.service.CommentService;
import com.fitset.global.security.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds/{feedId}/comments")
    public CommentListResponse getComments(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        return commentService.getComments(loginUserId, feedId);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/feeds/{feedId}/comments")
    public CreateCommentResponse createComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return commentService.createComment(loginUserId, feedId, request);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}")
    public void deleteComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        commentService.deleteComment(loginUserId, feedId, commentId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void likeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        commentService.likeComment(loginUserId, feedId, commentId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void unlikeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        commentService.unlikeComment(loginUserId, feedId, commentId);
    }
}
