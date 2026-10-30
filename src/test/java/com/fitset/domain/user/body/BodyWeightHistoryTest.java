package com.fitset.domain.user.body;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.fixture.user.BodyWeightHistoryFixture;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.error.FitsetErrorResponseException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("체중 기록")
class BodyWeightHistoryTest {

    @Nested
    @DisplayName("소유자를 확인할 때")
    class VerifyOwner {

        @Test
        @DisplayName("소유자가 아니면 BODY_WEIGHT_LOG_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            // given
            BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "72.40", "2026-07-25T07:30:00Z");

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
            BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(ownerId, "72.40", "2026-07-25T07:30:00Z");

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
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), BigDecimal.ZERO, Instant.now()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            assertThatThrownBy(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("-1.00"), Instant.now()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("양수면 만들어진다")
        void createdWhenPositive() {
            assertThatCode(() -> new BodyWeightHistory(UUID.randomUUID(), new BigDecimal("72.40"), Instant.now()))
                    .doesNotThrowAnyException();
        }
    }
}
