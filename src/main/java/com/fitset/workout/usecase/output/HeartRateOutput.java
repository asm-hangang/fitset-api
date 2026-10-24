package com.fitset.workout.usecase.output;

import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.WorkoutHeartRate;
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
