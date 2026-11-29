package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.infra.TestLoginProperties;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("테스트 로그인 서비스")
class TestLoginServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    UserRepository userRepository;

    @Mock
    TokenIssuer tokenIssuer;

    private TestLoginService testLoginService() {
        return new TestLoginService(new TestLoginProperties("seed-00", "test-key"), userRepository, tokenIssuer);
    }

    @Nested
    @DisplayName("테스트 계정으로 로그인할 때")
    class Login {

        @Test
        @DisplayName("테스트 계정이 있으면 그 사용자의 토큰을 돌려준다")
        void returnsTokenOfTestAccount() {
            UUID userId = UUID.randomUUID();
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
            ReflectionTestUtils.setField(user, "id", userId);
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00"))
                    .willReturn(Optional.of(user));
            given(tokenIssuer.issue(userId)).willReturn(new AuthToken("access", "refresh", 900));

            TokenResponse response = testLoginService().login("test-key");

            assertThat(response.accessToken()).isEqualTo("access");
            assertThat(response.refreshToken()).isEqualTo("refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
        }

        @Test
        @DisplayName("키가 다르면 UNAUTHORIZED 예외가 발생한다")
        void unauthorizedWhenKeyMismatched() {
            assertThatThrownBy(() -> testLoginService().login("wrong-key"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.UNAUTHORIZED);
        }

        @Test
        @DisplayName("키가 없으면 UNAUTHORIZED 예외가 발생한다")
        void unauthorizedWhenKeyMissing() {
            assertThatThrownBy(() -> testLoginService().login(null))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.UNAUTHORIZED);
        }

        @Test
        @DisplayName("테스트 계정이 없으면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenNoTestAccount() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00"))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> testLoginService().login("test-key"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
