package com.fitset.social.dto;

import com.fitset.social.domain.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreatePostRequest(
        @NotBlank @Size(max = 1000) String content,
        UUID workoutId
) {

    public Post toPost(UUID userId) {
        return new Post(userId, workoutId, content);
    }
}
