package com.fitset.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TestLoginServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    AuthTokenManager authTokenManager;

    private TestLoginService testLoginService() {
        return new TestLoginService(new TestLoginProperties("seed-00"), userRepository, authTokenManager);
    }

    @Nested
    class dev_에서는_테스트_계정으로_토큰을_발급한다 {

        @Test
        void 테스트_계정이_있으면_그_사용자의_토큰을_반환한다() {
            // given
            UUID userId = UUID.randomUUID();
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
            ReflectionTestUtils.setField(user, "id", userId);
            AuthToken token = new AuthToken("access", "refresh", 900);
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.of(user));
            given(authTokenManager.issue(userId)).willReturn(token);

            // when
            AuthToken issued = testLoginService().login();

            // then
            assertThat(issued).isEqualTo(token);
        }

        @Test
        void 테스트_계정이_없으면_USER_NOT_FOUND_예외() {
            // given
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> testLoginService().login())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
