package com.fitset.core.training.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.time.Instant;
import lombok.Getter;

@Getter
public final class WorkoutPeriod {
    private static final Duration MAX_PERIOD = Duration.ofHours(24);
    private static final Duration CLOCK_SKEW_TOLERANCE = Duration.ofMinutes(5);

    private final Instant startedAt;
    private final Instant endedAt;
    private final int activeDuration;

    public WorkoutPeriod(Instant startedAt, Instant endedAt, int activeDuration, Instant now) {
        Duration elapsed = Duration.between(startedAt, endedAt);
        if (elapsed.isNegative() || elapsed.compareTo(MAX_PERIOD) > 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        if (activeDuration < 0 || activeDuration > elapsed.toSeconds()) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        if (endedAt.isAfter(now.plus(CLOCK_SKEW_TOLERANCE))) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
    }
}
