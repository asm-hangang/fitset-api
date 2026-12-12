package com.fitset.core.ranking;

import com.fitset.core.support.AcceptanceTestSupport;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.test.context.bean.override.convention.TestBean;

public abstract class RankingAcceptanceSupport extends AcceptanceTestSupport {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @TestBean
    protected Clock clock;

    static Clock clock() {
        // Redis 만료는 실제 날짜를 따른다. 주·월이 바뀌는 날에도 한 시간 운동이 같은 집계 기간에 속하도록 정오에 고정한다.
        Instant noon = LocalDate.now(SEOUL).atTime(12, 0).atZone(SEOUL).toInstant();
        return Clock.fixed(noon, SEOUL);
    }

    protected Instant workoutStart() {
        return clock.instant().minusSeconds(3600);
    }
}
