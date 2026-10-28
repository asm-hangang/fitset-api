package com.fitset.core.domain.notification;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PushTokenTest {

    @Nested
    class 푸시_토큰은_512자_이하다 {

        @Test
        void 오백십이자면_만들어진다() {
            assertThatCode(() -> new PushToken(UUID.randomUUID(), "a".repeat(512))).doesNotThrowAnyException();
        }

        @Test
        void 오백십이자를_넘으면_INVALID_REQUEST_예외() {
            assertThatThrownBy(() -> new PushToken(UUID.randomUUID(), "a".repeat(513)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
