package com.fitset.fixture.user;

import com.fitset.exercise.domain.Muscle;
import com.fitset.user.domain.UserAvoidedMuscle;
import java.util.UUID;

public final class UserAvoidedMuscleFixture {

    private UserAvoidedMuscleFixture() {}

    public static UserAvoidedMuscle avoided(UUID userId, Muscle muscle) {
        return UserAvoidedMuscle.create(userId, muscle);
    }
}
