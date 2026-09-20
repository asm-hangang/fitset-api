package com.fitset.recovery.domain;

import com.fitset.exercise.domain.Muscle;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;

/**
 * 회복도 계산이 읽어 올 운동 기록의 구간. 가장 느리게 회복하는 부위에 맞춰 길이가 정해진다.
 */
public record RecoveryWindow(
        Instant from,
        Instant to
) {

    // 반감기의 8 배가 지나면 남는 기여가 1/256 이라 정수 퍼센트에 더는 보이지 않는다.
    // 더 짧게 끊으면 기록이 구간 밖으로 밀려나는 순간 회복도가 눈에 띄게 점프한다.
    private static final int SPAN_PER_HALF_LIFE = 8;

    public static RecoveryWindow of(Collection<Muscle> muscles, Instant now) {
        int slowestHalfLifeHours = muscles.stream().mapToInt(Muscle::recoveryHalfLifeHours).max().orElse(0);

        return new RecoveryWindow(now.minus(Duration.ofHours((long) slowestHalfLifeHours * SPAN_PER_HALF_LIFE)), now);
    }
}
