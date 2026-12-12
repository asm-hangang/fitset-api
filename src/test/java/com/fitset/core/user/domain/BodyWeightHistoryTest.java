package com.fitset.core.user.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("체중 기록")
class BodyWeightHistoryTest {
    private static final Instant NOW = Instant.parse("2026-07-25T07:30:00Z");

    @Nested
    @DisplayName("소유자를 확인할 때")
    class VerifyOwner {

        @Test
        @DisplayName("소유자가 아니면 BODY_WEIGHT_LOG_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            // given
            BodyWeightHistory history =
                    BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "72.40", "2026-07-25T07:30:00Z");

            // when & then
            assertThatThrownBy(() -> history.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }

        @Test
        @DisplayName("소유자가 요청하면 통과한다")
        void passesWhenOwner() {
            // given
            UUID ownerId = UUID.randomUUID();
            BodyWeightHistory history =
                    BodyWeightHistoryFixture.bodyWeightHistory(ownerId, "72.40", "2026-07-25T07:30:00Z");

            // when & then
            assertThatCode(() -> history.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }

    @Nested
    @DisplayName("체중 기록을 만들 때")
    class Create {

        @Test
        @DisplayName("체중이 0 이하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenWeightNotPositive() {
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), BigDecimal.ZERO, NOW, NOW))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("-1.00"), NOW, NOW))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("20kg 미만이거나 300kg 을 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenWeightOutOfRange() {
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("19.99"), NOW, NOW))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("300.01"), NOW, NOW))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("20kg·300kg 경계값은 만들어진다")
        void createdAtBounds() {
            assertThatCode(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("20.00"), NOW, NOW))
                    .doesNotThrowAnyException();
            assertThatCode(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("300.00"), NOW, NOW))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("측정 시각이 지금보다 5분 넘게 뒤면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenMeasuredInFuture() {
            assertThatCode(() -> new BodyWeightHistory(
                            UUID.randomUUID(), new BigDecimal("72.40"), NOW.plusSeconds(300), NOW))
                    .doesNotThrowAnyException();
            assertThatThrownBy(() -> new BodyWeightHistory(
                            UUID.randomUUID(),
                            new BigDecimal("72.40"),
                            NOW.plusSeconds(300).plusNanos(1),
                            NOW))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("양수면 만들어진다")
        void createdWhenPositive() {
            assertThatCode(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("72.40"), NOW, NOW))
                    .doesNotThrowAnyException();
        }
    }
}
