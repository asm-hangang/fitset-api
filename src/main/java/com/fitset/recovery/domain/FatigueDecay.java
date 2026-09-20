package com.fitset.recovery.domain;

import java.time.Duration;

/**
 * 피로가 반감기를 두고 줄어드는 곡선. 지금 얼마나 남았는지와, 어떤 값까지 줄기를 얼마나 기다려야 하는지를 함께 안다.
 */
public final class FatigueDecay {

    // 지수·로그는 BigDecimal 에 없다. 내보내는 회복도가 정수 퍼센트라 double 정밀도로 충분하다.
    private static final double HALF = 0.5;

    private FatigueDecay() {}

    public static double remainingAfter(Duration elapsed, int halfLifeHours) {
        return Math.pow(HALF, halfLivesIn(elapsed, halfLifeHours));
    }

    public static Duration timeToFall(double from, double to, int halfLifeHours) {
        double halfLives = Math.log(from / to) / Math.log(2);

        return Duration.ofSeconds(Math.round(halfLives * Duration.ofHours(halfLifeHours).toSeconds()));
    }

    private static double halfLivesIn(Duration elapsed, int halfLifeHours) {
        return (double) elapsed.toSeconds() / Duration.ofHours(halfLifeHours).toSeconds();
    }
}
