package com.fitset.unit.common.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.support.InternalPeriod;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class InternalPeriodTest {

    private static final int DEFAULT_LIMIT = 365;
    private static final int MAX_LIMIT = 1000;

    private static final LocalDate FROM = LocalDate.of(2026, 7, 1);
    private static final LocalDate TO = LocalDate.of(2026, 7, 31);

    private static InternalPeriod period(LocalDate from, LocalDate to, Integer limit) {
        return InternalPeriod.of(from, to, limit, DEFAULT_LIMIT, MAX_LIMIT);
    }

    @Nested
    class 조회_기간을_지정할_수_있다 {

        @Test
        void 날짜는_UTC_자정으로_해석한다() {
            // when
            InternalPeriod period = period(FROM, TO, null);

            // then
            assertThat(period.fromInclusive()).isEqualTo(Instant.parse("2026-07-01T00:00:00Z"));
        }

        @Test
        void to_당일_기록까지_걸리도록_toExclusive는_하루_뒤_자정이다() {
            // when
            InternalPeriod period = period(FROM, TO, null);

            // then
            assertThat(period.toExclusive()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        }

        @Test
        void from과_to가_같은_날이면_하루치_구간이_된다() {
            // when
            InternalPeriod period = period(TO, TO, null);

            // then
            assertThat(period.fromInclusive()).isEqualTo(Instant.parse("2026-07-31T00:00:00Z"));
            assertThat(period.toExclusive()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        }

        @Test
        void from이_to보다_늦으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> period(TO, FROM, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 조회_기간을_생략하면_기본_범위를_쓴다 {

        @Test
        void to를_생략하면_오늘까지_조회한다() {
            // given
            LocalDate today = LocalDate.now(ZoneOffset.UTC);

            // when
            InternalPeriod period = period(FROM, null, null);

            // then
            assertThat(period.toExclusive())
                    .isEqualTo(today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        }

        @Test
        void from을_생략하면_to로부터_180일_전부터_조회한다() {
            // when
            InternalPeriod period = period(null, TO, null);

            // then
            assertThat(period.fromInclusive()).isEqualTo(Instant.parse("2026-02-01T00:00:00Z"));
        }

        @Test
        void 둘_다_생략하면_오늘까지_180일_구간이_된다() {
            // given
            LocalDate today = LocalDate.now(ZoneOffset.UTC);

            // when
            InternalPeriod period = period(null, null, null);

            // then
            assertThat(period.fromInclusive())
                    .isEqualTo(today.minusDays(180).atStartOfDay(ZoneOffset.UTC).toInstant());
            assertThat(period.toExclusive())
                    .isEqualTo(today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        }
    }

    @Nested
    class 조회_개수를_지정할_수_있다 {

        @Test
        void limit을_생략하면_기본값을_쓴다() {
            // when & then
            assertThat(period(FROM, TO, null).limit()).isEqualTo(DEFAULT_LIMIT);
        }

        @Test
        void limit을_주면_그대로_쓴다() {
            // when & then
            assertThat(period(FROM, TO, 50).limit()).isEqualTo(50);
        }

        @Test
        void limit이_최대값과_같으면_통과한다() {
            // when & then
            assertThatCode(() -> period(FROM, TO, MAX_LIMIT)).doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, MAX_LIMIT + 1})
        void limit이_1_미만이거나_최대값을_넘으면_INVALID_REQUEST_예외(int limit) {
            // when & then
            assertThatThrownBy(() -> period(FROM, TO, limit))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
