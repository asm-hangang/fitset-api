package com.fitset.api.auth.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.api.auth.login.dto.TokenResponse;
import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.api.config.TestLoginProperties;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TestLoginServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    UserRepository userRepository;

    @Mock
    TokenIssueService tokenIssueService;

    private TestLoginService testLoginService() {
        return new TestLoginService(new TestLoginProperties("seed-00"), userRepository, tokenIssueService);
    }

    @Nested
    class dev_에서는_테스트_계정으로_토큰을_발급한다 {

        @Test
        void 테스트_계정이_있으면_그_사용자의_토큰을_반환한다() {
            UUID userId = UUID.randomUUID();
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
            ReflectionTestUtils.setField(user, "id", userId);
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.of(user));
            given(tokenIssueService.issue(userId)).willReturn(new AuthToken("access", "refresh", 900));

            TokenResponse response = testLoginService().login();

            assertThat(response.accessToken()).isEqualTo("access");
            assertThat(response.refreshToken()).isEqualTo("refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
        }

        @Test
        void 테스트_계정이_없으면_USER_NOT_FOUND_예외() {
            given(userRepository.findByProviderAndProviderUserId(AuthProvider.KAKAO, "seed-00")).willReturn(Optional.empty());

            assertThatThrownBy(() -> testLoginService().login())
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }
    }
}
