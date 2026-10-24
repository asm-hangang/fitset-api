package com.fitset.workout.usecase.output;

import com.fitset.social.dto.UserSummaryResponse;
import java.time.Instant;
import java.util.UUID;

public record CommentOutput(
        UUID id,
        UserSummaryResponse author,
        String content,
        long likeCount,
        boolean likedByMe,
        Instant createdAt
) {
}
