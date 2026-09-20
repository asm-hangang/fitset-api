package com.fitset.user.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.fixture.user.BodyWeightHistoryFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BodyWeightHistoryTest {

    @Nested
    class 사용자는_본인_체중_기록만_다룰_수_있다 {

        @Test
        void 소유자가_아니면_BODY_WEIGHT_LOG_FORBIDDEN_예외() {
            // given
            BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(UUID.randomUUID(), "72.40", "2026-07-25T07:30:00Z");

            // when & then
            assertThatThrownBy(() -> history.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.BODY_WEIGHT_LOG_FORBIDDEN);
        }

        @Test
        void 소유자가_요청하면_통과한다() {
            // given
            UUID ownerId = UUID.randomUUID();
            BodyWeightHistory history = BodyWeightHistoryFixture.bodyWeightHistory(ownerId, "72.40", "2026-07-25T07:30:00Z");

            // when & then
            assertThatCode(() -> history.verifyOwner(ownerId)).doesNotThrowAnyException();
        }
    }
}
