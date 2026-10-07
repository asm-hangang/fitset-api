package com.fitset.social.domain;

import java.util.UUID;

public record CommentDeletedEvent(
        UUID commentId
) {
}
