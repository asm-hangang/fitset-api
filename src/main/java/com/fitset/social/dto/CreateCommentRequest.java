package com.fitset.social.dto;

import com.fitset.social.domain.Post;
import com.fitset.social.domain.PostComment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateCommentRequest(
        @NotBlank @Size(max = 500) String content
) {

    public PostComment addTo(Post post, UUID userId) {
        return post.addComment(userId, content);
    }
}
