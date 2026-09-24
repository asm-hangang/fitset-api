package com.fitset.auth.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TestLoginServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    AuthTokenManager authTokenManager;

    @Nested
    class 테스트_계정이_설정되지_않은_환경에서는_테스트_로그인을_막는다 {

        @Test
        void 테스트_계정_설정이_비어_있으면_TEST_LOGIN_DISABLED_예외() {
            // given
            TestLoginService testLoginService =
                    new TestLoginService(new TestLoginProperties(" "), userRepository, authTokenManager);

            // when & then
            assertThatThrownBy(testLoginService::login)
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.TEST_LOGIN_DISABLED);
        }
    }
}
