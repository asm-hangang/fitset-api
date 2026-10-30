package com.fitset.api.user.profile.dto;

import com.fitset.core.domain.user.profile.UserProfile;
import java.util.UUID;

public record CreateUserProfileResponse(
        UUID profileId
) {

    public static CreateUserProfileResponse from(UserProfile profile) {
        return new CreateUserProfileResponse(profile.getId());
    }
}
