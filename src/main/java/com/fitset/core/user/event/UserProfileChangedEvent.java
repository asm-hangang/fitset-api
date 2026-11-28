package com.fitset.core.user.event;

import java.util.UUID;

public record UserProfileChangedEvent(
        UUID userId
) {
}
