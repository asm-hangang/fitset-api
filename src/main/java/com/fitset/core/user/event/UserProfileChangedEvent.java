package com.fitset.domain.user.profile;

import java.util.UUID;

public record UserProfileChangedEvent(
        UUID userId
) {
}
