package com.fitset.domain.training.recovery;

import java.time.Duration;

public record HalfLife(int hours) {

    private static final double HALF = 0.5;

    public Duration duration() {
        return Duration.ofHours(hours);
    }

    public double remainingAfter(Duration elapsed) {
        return Math.pow(HALF, (double) elapsed.toSeconds() / duration().toSeconds());
    }

    public Duration timeToFall(double from, double to) {
        double halfLives = Math.log(from / to) / Math.log(2);

        return Duration.ofSeconds(Math.round(halfLives * duration().toSeconds()));
    }
}
