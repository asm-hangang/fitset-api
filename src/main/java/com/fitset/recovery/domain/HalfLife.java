package com.fitset.recovery.domain;

import java.time.Duration;

/**
 * 한 부위의 피로가 절반으로 줄기까지 걸리는 시간. 그 속도로 지금 얼마나 남았는지와,
 * 어떤 값까지 줄기를 얼마나 기다려야 하는지를 스스로 안다.
 */
public record HalfLife(int hours) {

    // 지수·로그는 BigDecimal 에 없다. 내보내는 회복도가 정수 퍼센트라 double 정밀도로 충분하다.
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
