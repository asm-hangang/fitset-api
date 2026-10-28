package com.fitset.api.social.comment.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.comment.CreateCommentUseCase;
import com.fitset.api.social.comment.DeleteCommentUseCase;
import com.fitset.api.social.comment.LikeCommentUseCase;
import com.fitset.api.social.comment.UnlikeCommentUseCase;
import com.fitset.api.social.comment.controller.dto.CreateCommentRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CommentController {

    private final CreateCommentUseCase createCommentUseCase;
    private final DeleteCommentUseCase deleteCommentUseCase;

    private final LikeCommentUseCase likeCommentUseCase;
    private final UnlikeCommentUseCase unlikeCommentUseCase;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/feeds/{feedId}/comments")
    public CreateCommentUseCase.Output createComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return createCommentUseCase.execute(request.toInput(loginUserId, feedId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}")
    public void deleteComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        deleteCommentUseCase.execute(new DeleteCommentUseCase.Input(loginUserId, feedId, commentId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void likeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        likeCommentUseCase.execute(new LikeCommentUseCase.Input(loginUserId, feedId, commentId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/comments/{commentId}/likes")
    public void unlikeComment(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId,
            @PathVariable UUID commentId
    ) {
        unlikeCommentUseCase.execute(new UnlikeCommentUseCase.Input(loginUserId, feedId, commentId));
    }
}
