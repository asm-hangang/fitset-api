package com.fitset.core.ranking;

import com.fitset.core.support.AcceptanceTestSupport;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.test.context.bean.override.convention.TestBean;

public abstract class RankingAcceptanceSupport extends AcceptanceTestSupport {

    // 운동 시작과 집계 기준을 맞춘다. Redis 만료 시각은 실제 시계 기준이라 최근 한 시간을 사용한다.
    @TestBean
    protected Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.now().minusSeconds(3600), ZoneOffset.UTC);
    }

    protected Instant workoutEnd() {
        return clock.instant().plusSeconds(3600);
    }
}
