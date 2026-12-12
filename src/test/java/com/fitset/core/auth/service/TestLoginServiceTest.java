package com.fitset.core.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.infra.TestLoginProperties;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("테스트 로그인 서비스")
class TestLoginServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    UserRepository userRepository;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    JwtProvider jwtProvider;

    @Mock
    RefreshTokenGenerator refreshTokenGenerator;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private final UUID userId = UUID.randomUUID();

    private TestLoginService testLoginService() {
        return new TestLoginService(
                new TestLoginProperties("seed-00", "test-key"),
                userRepository,
                new TokenService(jwtProvider, refreshTokenGenerator, refreshTokenRepository, eventPublisher));
    }

    private void testAccountExists() {
        SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
        ReflectionTestUtils.setField(user, "id", userId);
        given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00"))
                .willReturn(Optional.of(user));
    }

    private void tokensGenerated() {
        given(jwtProvider.createAccessToken(userId)).willReturn("access");
        given(refreshTokenGenerator.generate()).willReturn("refresh");
        given(refreshTokenGenerator.expiresAt()).willReturn(Instant.now().plus(30, ChronoUnit.DAYS));
    }

    @Nested
    @DisplayName("테스트 계정으로 로그인할 때")
    class Login {

        @Test
        @DisplayName("키가 맞고 테스트 계정이 있으면 토큰을 발급해 돌려준다")
        void returnsIssuedToken() {
            testAccountExists();
            tokensGenerated();
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            TokenResponse response = testLoginService().login("test-key");

            assertThat(response.accessToken()).isEqualTo("access");
            assertThat(response.refreshToken()).isEqualTo("refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(userId);
            assertThat(captor.getValue().getTokenValue()).isEqualTo("refresh");
        }

        @Test
        @DisplayName("이미 발급한 refresh 토큰이 있으면 저장하지 않고 회전한다")
        void rotatesWithoutSavingWhenExists() {
            testAccountExists();
            tokensGenerated();
            RefreshToken existing =
                    new RefreshToken(userId, "old-refresh", Instant.now().plus(1, ChronoUnit.DAYS));
            given(refreshTokenRepository.findByUserId(userId)).willReturn(Optional.of(existing));

            testLoginService().login("test-key");

            assertThat(existing.getTokenValue()).isEqualTo("refresh");
            verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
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
        @DisplayName("테스트 계정이 없으면 USER_NOT_FOUND 예외가 발생하고 토큰을 발급하지 않는다")
        void userNotFoundWhenNoTestAccount() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00"))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> testLoginService().login("test-key"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
            verifyNoInteractions(jwtProvider, refreshTokenRepository);
        }
    }
}
