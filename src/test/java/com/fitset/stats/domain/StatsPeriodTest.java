package com.fitset.stats.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.time.Instant;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StatsPeriodTest {

    @Nested
    class 기간의_경계는_KST_로_끊는다 {

        @Test
        void 시작은_KST_from_0시이고_UTC_로는_전날_15시다() {
            assertThat(new StatsPeriod("2026-07-03", "2026-07-09").startInclusive())
                    .isEqualTo(Instant.parse("2026-07-02T15:00:00Z"));
        }

        @Test
        void to_는_포함하는_날이라_끝은_그_다음날_KST_0시다() {
            assertThat(new StatsPeriod("2026-07-03", "2026-07-09").endExclusive())
                    .isEqualTo(Instant.parse("2026-07-09T15:00:00Z"));
        }

        @Test
        void 하루만_조회해도_그_날_24시간이_잡힌다() {
            StatsPeriod period = new StatsPeriod("2026-07-03", "2026-07-03");

            assertThat(period.startInclusive()).isEqualTo(Instant.parse("2026-07-02T15:00:00Z"));
            assertThat(period.endExclusive()).isEqualTo(Instant.parse("2026-07-03T15:00:00Z"));
        }

        @Test
        void 달을_넘겨도_이어진다() {
            assertThat(new StatsPeriod("2026-07-28", "2026-08-03").endExclusive())
                    .isEqualTo(Instant.parse("2026-08-03T15:00:00Z"));
        }
    }

    @Nested
    class 잘못된_기간은_받지_않는다 {

        @Test
        void 시작이_종료보다_뒤면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new StatsPeriod("2026-07-09", "2026-07-03"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 형식이_어긋나면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new StatsPeriod("2026-07", "2026-07-09"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void 값이_없으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new StatsPeriod(null, "2026-07-09"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }
}
