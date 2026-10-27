package com.fitset.core.domain.auth;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.common.exception.custom.FitsetInitializationException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TestLoginPropertiesTest {

    @Nested
    class 테스트_계정이_비면_기동을_막는다 {

        @Test
        void provider_user_id_가_없으면_예외() {
            assertThatThrownBy(() -> new TestLoginProperties(null))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 provider-user-id 가 입력되지 않았습니다");
        }

        @Test
        void provider_user_id_가_공백이면_예외() {
            assertThatThrownBy(() -> new TestLoginProperties(" "))
                    .isInstanceOf(FitsetInitializationException.class)
                    .hasMessage("테스트 로그인 provider-user-id 가 입력되지 않았습니다");
        }
    }
}
