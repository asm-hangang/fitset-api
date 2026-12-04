package com.fitset.core.auth.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.service.TestLoginService;
import com.fitset.core.auth.service.TokenService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("테스트 로그인 파사드")
class TestLoginFacadeTest {

    @Mock
    TestLoginService testLoginService;

    @Mock
    TokenService tokenService;

    @InjectMocks
    TestLoginFacade testLoginFacade;

    @Nested
    @DisplayName("테스트 계정으로 로그인할 때")
    class Login {

        @Test
        @DisplayName("인증된 사용자의 토큰을 발급해 돌려준다")
        void returnsIssuedToken() {
            UUID userId = UUID.randomUUID();
            SocialUser user = new SocialUser(AuthProvider.KAKAO, "seed-00", "seed00@fitset.invalid");
            ReflectionTestUtils.setField(user, "id", userId);
            given(testLoginService.authenticate("test-key")).willReturn(user);
            given(tokenService.issue(userId)).willReturn(new AuthToken("access", "refresh", 900));

            TokenResponse response = testLoginFacade.login("test-key");

            assertThat(response.accessToken()).isEqualTo("access");
            assertThat(response.refreshToken()).isEqualTo("refresh");
            assertThat(response.tokenType()).isEqualTo("Bearer");
        }
    }
}
