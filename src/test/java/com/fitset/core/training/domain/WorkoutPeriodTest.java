package com.fitset.core.training.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("운동 기간")
class WorkoutPeriodTest {
    private static final Instant NOW = Instant.parse("2026-07-03T09:00:00Z");

    @ParameterizedTest
    @CsvSource({"-1,0", "3600,-1", "3600,3601", "86401,3600"})
    @DisplayName("종료가 시작보다 빠르거나 24시간을 초과하거나 실제 운동 시간이 범위를 벗어나면 거절한다")
    void rejectsInvalidPeriod(int elapsed, int active) {
        assertThatThrownBy(() -> new WorkoutPeriod(NOW.minusSeconds(elapsed), NOW, active, NOW))
                .isInstanceOf(FitsetErrorResponseException.class)
                .extracting("errorCode")
                .isEqualTo(ClientErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("24시간 전부 운동한 기록은 허용한다")
    void acceptsFullDay() {
        assertThatCode(() -> new WorkoutPeriod(NOW.minus(Duration.ofDays(1)), NOW, 86400, NOW))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("미래 5분까지 허용하고 1나노초만 넘어도 거절한다")
    void allowsExactlyFiveMinutesOfClockSkew() {
        Instant limit = NOW.plus(Duration.ofMinutes(5));
        assertThatCode(() -> new WorkoutPeriod(NOW, limit, 300, NOW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new WorkoutPeriod(NOW, limit.plusNanos(1), 300, NOW))
                .isInstanceOf(FitsetErrorResponseException.class)
                .extracting("errorCode")
                .isEqualTo(ClientErrorCode.INVALID_REQUEST);
    }
}
