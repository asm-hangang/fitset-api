package com.fitset.api.workout.usecase.output;

import com.fitset.core.domain.workout.HeartRateBar;
import com.fitset.core.domain.workout.WorkoutHeartRate;
import java.util.List;

public record HeartRateOutput(
        int averageBpm,
        Integer maxBpm,
        List<HeartRateBar> bars,
        List<Integer> zoneSeconds
) {

    public static HeartRateOutput of(WorkoutHeartRate heartRate, boolean owner) {
        return new HeartRateOutput(heartRate.getAverageBpm(), owner ? heartRate.getMaxBpm() : null,
                heartRate.getBars(), heartRate.getZoneSeconds());
    }
}
