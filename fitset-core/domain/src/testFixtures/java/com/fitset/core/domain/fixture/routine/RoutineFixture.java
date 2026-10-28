package com.fitset.core.domain.fixture.routine;

import com.fitset.core.domain.routine.Routine;
import java.util.UUID;

public final class RoutineFixture {

    private RoutineFixture() {}

    public static Routine routine(UUID userId, String name) {
        return new Routine(userId, UUID.randomUUID(), name, false);
    }
}
