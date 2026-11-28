package com.fitset.core.notification.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("푸시 토큰")
class PushTokenTest {

    @Nested
    @DisplayName("토큰을 만들 때")
    class Create {

        @Test
        @DisplayName("512자면 만들어진다")
        void createsAtFiveHundredTwelve() {
            assertThatCode(() -> new PushToken(UUID.randomUUID(), "a".repeat(512)))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("512자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenOverFiveHundredTwelve() {
            assertThatThrownBy(() -> new PushToken(UUID.randomUUID(), "a".repeat(513)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
