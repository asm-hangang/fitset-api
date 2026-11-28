package com.fitset.core.user.dto;

import com.fitset.core.user.domain.UserProfile;
import java.util.UUID;

public record CreateUserProfileResponse(
        UUID profileId
) {

    public static CreateUserProfileResponse from(UserProfile profile) {
        return new CreateUserProfileResponse(profile.getId());
    }
}
