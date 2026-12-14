package com.fitset.core.ranking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.training.domain.WorkoutMonth;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.LongRange;

class RankingPropertyTest {

    @Property(tries = 500, seed = "766")
    void volumeRoundTripsAtHundredths(@ForAll @LongRange(min = 0, max = 100000000000L) long grams) {
        BigDecimal volume = BigDecimal.valueOf(grams, 3);
        assertThat(UserVolume.volumeOf(UserVolume.scoreOf(volume)))
                .isEqualByComparingTo(volume.setScale(2, RoundingMode.HALF_UP));
    }

    @Property(tries = 500, seed = "767")
    void windowsPartitionKoreanTime(
            @ForAll @LongRange(min = 946684800, max = 4102444799L) long second, @ForAll RankingPeriod period) {
        Instant now = Instant.ofEpochSecond(second);
        RankingWindow window = RankingWindow.of(period, now);
        assertThat(now).isAfterOrEqualTo(window.startInclusive()).isBefore(window.endExclusive());
        assertThat(RankingWindow.of(period, window.endExclusive()).startInclusive())
                .isEqualTo(window.endExclusive());
        assertThat(RankingWindow.of(period, window.startInclusive().minusNanos(1))
                        .endExclusive())
                .isEqualTo(window.startInclusive());
        if (period == RankingPeriod.MONTHLY) {
            WorkoutMonth month = WorkoutMonth.of(YearMonth.from(now.atZone(ZoneId.of("Asia/Seoul"))));
            assertThat(window).isEqualTo(new RankingWindow(month.startInclusive(), month.endExclusive()));
        }
    }
}
