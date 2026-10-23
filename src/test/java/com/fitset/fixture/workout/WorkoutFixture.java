package com.fitset.fixture.workout;

import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerExerciseRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerFeedRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerHeartRateRequest;
import com.fitset.workout.dto.CreateWorkoutRequest.InnerSetRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class WorkoutFixture {

    public static final Instant STARTED_AT = Instant.parse("2026-07-03T09:00:00Z");
    public static final Instant ENDED_AT = Instant.parse("2026-07-03T10:05:00Z");
    public static final int ACTIVE_DURATION_SECONDS = 3600;
    public static final int AVERAGE_BPM = 135;
    public static final int MAX_BPM = 190;
    public static final List<Integer> ZONE_SECONDS = List.of(0, 600, 1800, 900, 300);

    private WorkoutFixture() {}

    /** 막대 40개 중 마지막 칸은 잰 값이 없어 비어 있다. */
    public static InnerHeartRateRequest heartRateRequest() {
        List<HeartRateBar> bars = new ArrayList<>(Collections.nCopies(40, new HeartRateBar(120, 150)));
        bars.set(39, null);

        return new InnerHeartRateRequest(AVERAGE_BPM, MAX_BPM, bars, ZONE_SECONDS);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(UUID workoutTemplateId, UUID exerciseId) {
        return benchWorkoutRequest(workoutTemplateId, exerciseId, STARTED_AT, ENDED_AT);
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt
    ) {
        return benchWorkoutRequest(workoutTemplateId, exerciseId, startedAt, endedAt, null,
                new InnerFeedRequest(null, FeedVisibility.PUBLIC, false, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequest(
            UUID exerciseId,
            FeedVisibility visibility,
            boolean hideWeight
    ) {
        return benchWorkoutRequest(null, exerciseId, STARTED_AT, ENDED_AT, null,
                new InnerFeedRequest(null, visibility, hideWeight, null));
    }

    public static CreateWorkoutRequest benchWorkoutRequestWithHeartRate(UUID exerciseId, boolean hideHeartRate) {
        return benchWorkoutRequest(null, exerciseId, STARTED_AT, ENDED_AT, heartRateRequest(),
                new InnerFeedRequest(null, FeedVisibility.PUBLIC, false, hideHeartRate));
    }

    private static CreateWorkoutRequest benchWorkoutRequest(
            UUID workoutTemplateId,
            UUID exerciseId,
            Instant startedAt,
            Instant endedAt,
            InnerHeartRateRequest heartRate,
            InnerFeedRequest feed
    ) {
        return new CreateWorkoutRequest(UUID.randomUUID(), workoutTemplateId, startedAt, endedAt, ACTIVE_DURATION_SECONDS,
                List.of(new InnerExerciseRequest(exerciseId, List.of(
                        new InnerSetRequest(new BigDecimal("60.00"), 10, 45, 90),
                        new InnerSetRequest(new BigDecimal("60.00"), 8, 40, 0)))),
                heartRate,
                feed);
    }
}
