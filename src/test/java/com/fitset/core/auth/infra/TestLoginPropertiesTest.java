package com.fitset.core.auth.infra;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.global.exception.FitsetInitializationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("테스트 로그인 설정값")
class TestLoginPropertiesTest {

    @Nested
    @DisplayName("테스트 계정을 검증할 때")
    class Validation {

        @Test
        @DisplayName("provider-user-id 가 없으면 예외가 발생한다")
        void throwsWhenProviderUserIdMissing() {
            assertThatThrownBy(() -> new TestLoginProperties(null, "test-key"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 provider-user-id 가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("provider-user-id 가 공백이면 예외가 발생한다")
        void throwsWhenProviderUserIdBlank() {
            assertThatThrownBy(() -> new TestLoginProperties(" ", "test-key"))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 provider-user-id 가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("key 가 없으면 예외가 발생한다")
        void throwsWhenKeyMissing() {
            assertThatThrownBy(() -> new TestLoginProperties("seed-00", null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 key 가 입력되지 않았습니다");
        }

        @Test
        @DisplayName("key 가 공백이면 예외가 발생한다")
        void throwsWhenKeyBlank() {
            assertThatThrownBy(() -> new TestLoginProperties("seed-00", " "))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 key 가 입력되지 않았습니다");
        }
    }
}
