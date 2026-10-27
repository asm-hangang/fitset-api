package com.fitset.api.workout.usecase.output;

import com.fitset.api.social.usecase.output.UserSummaryOutput;
import java.time.Instant;
import java.util.UUID;

public record CommentOutput(
        UUID id,
        UserSummaryOutput author,
        String content,
        long likeCount,
        boolean likedByMe,
        Instant createdAt
) {
}
