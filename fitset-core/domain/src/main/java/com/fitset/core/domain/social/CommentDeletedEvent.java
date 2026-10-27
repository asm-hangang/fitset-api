package com.fitset.core.domain.social;

import java.util.UUID;

public record CommentDeletedEvent(
        UUID commentId
) {
}
