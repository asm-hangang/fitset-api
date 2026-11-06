package com.fitset.domain.social.comment;

import java.util.UUID;

public record CommentDeletingEvent(UUID commentId) {
}
