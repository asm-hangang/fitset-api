package com.fitset.api.dto;

import com.fitset.domain.user.profile.UserProfile;
import java.util.UUID;

public record CreateUserProfileResponse(
        UUID profileId
) {

    public static CreateUserProfileResponse from(UserProfile profile) {
        return new CreateUserProfileResponse(profile.getId());
    }
}
