package com.fitset.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset._common.exception.custom.FitsetErrorResponseException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
import com.fitset.auth.service.AuthTokenService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TestLoginUseCaseTest {

    @Mock
    UserRepository userRepository;

    @Mock
    AuthTokenService authTokenService;

    private TestLoginUseCase testLoginUseCase() {
        return new TestLoginUseCase(new TestLoginProperties("seed-00"), userRepository, authTokenService);
    }

    @Nested
    class dev_에서는_테스트_계정으로_토큰을_발급한다 {

        @Test
        void 테스트_계정이_있으면_그_사용자의_토큰을_반환한다() {
            UUID userId = UUID.randomUUID();
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
            ReflectionTestUtils.setField(user, "id", userId);
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.of(user));
            given(authTokenService.issue(userId)).willReturn(new AuthToken("access", "refresh", 900));

            TestLoginUseCase.Output output = testLoginUseCase().execute();

            assertThat(output.accessToken()).isEqualTo("access");
            assertThat(output.refreshToken()).isEqualTo("refresh");
            assertThat(output.tokenType()).isEqualTo("Bearer");
        }

        @Test
        void 테스트_계정이_없으면_USER_NOT_FOUND_예외() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.empty());

            assertThatThrownBy(() -> testLoginUseCase().execute())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
