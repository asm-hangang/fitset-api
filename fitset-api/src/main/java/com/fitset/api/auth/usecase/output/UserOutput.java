package com.fitset.api.auth.usecase.output;

import com.fitset.core.domain.auth.SocialUser;
import java.util.UUID;

public record UserOutput(
        UUID id,
        String provider,
        String email
) {

    public static UserOutput of(SocialUser user) {
        return new UserOutput(user.getId(), user.getProvider().name(), user.getEmail());
    }
}
