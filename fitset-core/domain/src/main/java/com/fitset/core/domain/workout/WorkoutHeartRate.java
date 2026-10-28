package com.fitset.core.domain.workout;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "workout_heart_rate")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutHeartRate extends BaseEntity {

    private static final int BAR_COUNT = 40;
    private static final int ZONE_COUNT = 5;

    @Column(name = "workout_id", nullable = false, unique = true)
    private UUID workoutId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "average_bpm", nullable = false)
    private int averageBpm;

    @Column(name = "max_bpm", nullable = false)
    private int maxBpm;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "json")
    private List<HeartRateBar> bars;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "zone_seconds", nullable = false, columnDefinition = "json")
    private List<Integer> zoneSeconds;

    public WorkoutHeartRate(
            Workout workout,
            int averageBpm,
            int maxBpm,
            List<HeartRateBar> bars,
            List<Integer> zoneSeconds
    ) {
        verifyBpm(averageBpm, maxBpm);
        verifyBarCount(bars);
        verifyZoneSeconds(zoneSeconds);
        this.workoutId = workout.getId();
        this.userId = workout.getUserId();
        this.averageBpm = averageBpm;
        this.maxBpm = maxBpm;
        this.bars = bars;
        this.zoneSeconds = zoneSeconds;
    }

    public boolean isMaxBpmHiddenFrom(UUID viewerId) {
        return !userId.equals(viewerId);
    }

    private static void verifyBpm(int averageBpm, int maxBpm) {
        if (averageBpm <= 0 || maxBpm <= 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyBarCount(List<HeartRateBar> bars) {
        if (bars.size() != BAR_COUNT) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    private static void verifyZoneSeconds(List<Integer> zoneSeconds) {
        if (zoneSeconds.size() != ZONE_COUNT || zoneSeconds.stream().anyMatch(seconds -> seconds < 0)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
