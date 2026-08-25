package com.fitset.fixture.user;

import com.fitset.user.avoidedmuscle.domain.UserAvoidedMuscle;
import java.util.UUID;

public final class UserAvoidedMuscleFixture {

    private UserAvoidedMuscleFixture() {}

    public static UserAvoidedMuscle avoided(UUID userId, UUID muscleId) {
        return UserAvoidedMuscle.create(userId, muscleId);
    }
}
