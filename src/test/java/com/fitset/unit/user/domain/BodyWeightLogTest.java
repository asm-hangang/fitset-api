package com.fitset.unit.user.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.BodyWeightLog;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BodyWeightLogTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final BigDecimal WEIGHT_KG = new BigDecimal("72.40");
    private static final Instant MEASURED_AT = Instant.parse("2026-07-25T07:30:00Z");

    @Nested
    class 사용자는_체중을_기록할_수_있다 {

        @Test
        void 유효한_값이면_필드가_채워진다() {
            // when
            BodyWeightLog log = BodyWeightLog.create(USER_ID, WEIGHT_KG, MEASURED_AT);

            // then
            assertThat(log.getUserId()).isEqualTo(USER_ID);
            assertThat(log.getWeightKg()).isEqualByComparingTo(WEIGHT_KG);
            assertThat(log.getMeasuredAt()).isEqualTo(MEASURED_AT);
        }

        @Test
        void userId가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> BodyWeightLog.create(null, WEIGHT_KG, MEASURED_AT))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void weightKg가_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> BodyWeightLog.create(USER_ID, null, MEASURED_AT))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void measuredAt이_없으면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> BodyWeightLog.create(USER_ID, WEIGHT_KG, null))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }

        @Test
        void weightKg가_0_이하면_INVALID_REQUEST_예외() {
            // when & then
            assertThatThrownBy(() -> BodyWeightLog.create(USER_ID, BigDecimal.ZERO, MEASURED_AT))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_REQUEST);
        }
    }

    @Nested
    class 체중_기록은_본인만_다룰_수_있다 {

        @Test
        void 소유자가_요청하면_통과한다() {
            // given
            BodyWeightLog log = BodyWeightLog.create(USER_ID, WEIGHT_KG, MEASURED_AT);

            // when & then
            assertThatCode(() -> log.verifyOwner(USER_ID)).doesNotThrowAnyException();
        }

        @Test
        void 타인이_요청하면_BODY_WEIGHT_LOG_FORBIDDEN_예외() {
            // given
            BodyWeightLog log = BodyWeightLog.create(USER_ID, WEIGHT_KG, MEASURED_AT);

            // when & then
            assertThatThrownBy(() -> log.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }
    }
}
