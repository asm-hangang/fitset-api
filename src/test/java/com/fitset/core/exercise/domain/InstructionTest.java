package com.fitset.core.exercise.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("종목 설명 단계")
class InstructionTest {

    @Nested
    @DisplayName("만들 때")
    class Create {

        @Test
        @DisplayName("500자면 만들어진다")
        void createdAtFiveHundred() {
            assertThatCode(() -> new Instruction(1, "가".repeat(500))).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("500자를 넘으면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenContentOverLimit() {
            assertThatThrownBy(() -> new Instruction(1, "가".repeat(501)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
