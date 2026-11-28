package com.fitset.core.social.event;

import com.fitset.core.social.domain.Follow;


public record FollowedEvent(
        Follow follow
) {
}
