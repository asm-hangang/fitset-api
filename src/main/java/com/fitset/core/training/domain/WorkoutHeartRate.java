package com.fitset.core.training.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "workout_heart_rate")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutHeartRate {

    private static final int BAR_COUNT = 40;
    private static final int ZONE_COUNT = 5;

    @Id
    @Column(name = "workout_id")
    private @Nullable UUID id;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private @Nullable Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private @Nullable Instant updatedAt;

    @MapsId
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_id", nullable = false)
    @Getter(AccessLevel.NONE)
    private Workout workout;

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
            Workout workout, int averageBpm, int maxBpm, List<HeartRateBar> bars, List<Integer> zoneSeconds) {
        verifyBpm(averageBpm, maxBpm);
        verifyBarCount(bars);
        verifyZoneSeconds(zoneSeconds);
        this.workout = workout;
        this.userId = workout.getUserId();
        this.averageBpm = averageBpm;
        this.maxBpm = maxBpm;
        this.bars = new ArrayList<>(bars);
        this.zoneSeconds = List.copyOf(zoneSeconds);
    }

    public boolean isMaxBpmHiddenFrom(UUID viewerId) {
        return !userId.equals(viewerId);
    }

    private static void verifyBpm(int averageBpm, int maxBpm) {
        if (averageBpm <= 0 || maxBpm > HeartRateBar.MAX_BPM || averageBpm > maxBpm) {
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

    public List<HeartRateBar> getBars() {
        return Collections.unmodifiableList(bars);
    }

    public List<Integer> getZoneSeconds() {
        return Collections.unmodifiableList(zoneSeconds);
    }
}
