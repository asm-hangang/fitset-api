package com.fitset.api.social.comment.controller.dto;

import com.fitset.api.social.comment.CreateCommentUseCase;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank String content
) {

    public CreateCommentUseCase.Input toInput(UUID loginUserId, UUID feedId) {
        return new CreateCommentUseCase.Input(loginUserId, feedId, content);
    }
}
