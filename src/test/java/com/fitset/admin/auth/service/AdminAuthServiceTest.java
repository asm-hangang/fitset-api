package com.fitset.admin.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.dto.AdminLoginRequest;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 인증 서비스")
class AdminAuthServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AdminAccountRepository adminAccountRepository;

    @Mock
    JwtProvider jwtProvider;

    AdminAuthService adminAuthService;

    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adminAuthService =
                new AdminAuthService(adminAccountRepository, AdminAccountFixture.PASSWORD_ENCODER, jwtProvider);
    }

    private AdminAccount adminAccount() {
        AdminAccount admin = AdminAccountFixture.admin();
        ReflectionTestUtils.setField(admin, "id", adminId);

        return admin;
    }

    @Nested
    @DisplayName("로그인할 때")
    class Login {

        private AdminLoginResponse login(String password) {
            return adminAuthService.login(new AdminLoginRequest(AdminAccountFixture.LOGIN_ID, password));
        }

        @Test
        @DisplayName("없는 아이디면 ADMIN_LOGIN_FAILED 예외가 발생한다")
        void loginFailedWhenUnknownLoginId() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> login(AdminAccountFixture.PASSWORD))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
        }

        @Test
        @DisplayName("비밀번호가 다르면 ADMIN_LOGIN_FAILED 예외가 발생하고 토큰을 발급하지 않는다")
        void loginFailedAndNoTokenWhenWrongPassword() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID))
                    .willReturn(Optional.of(adminAccount()));

            assertThatThrownBy(() -> login("wrong-password"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
            verify(jwtProvider, never()).createAdminAccessToken(any());
        }

        @Test
        @DisplayName("비밀번호가 맞으면 Bearer 액세스 토큰을 발급한다")
        void issuesBearerTokenWhenPasswordMatches() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID))
                    .willReturn(Optional.of(adminAccount()));
            given(jwtProvider.createAdminAccessToken(adminId)).willReturn("admin-jwt");
            given(jwtProvider.getAdminAccessTokenTtlSeconds()).willReturn(3600L);

            AdminLoginResponse response = login(AdminAccountFixture.PASSWORD);

            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessToken()).isEqualTo("admin-jwt");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(3600L);
        }
    }

    @Nested
    @DisplayName("내 정보를 조회할 때")
    class GetMe {

        @Test
        @DisplayName("존재하지 않는 관리자면 ADMIN_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminAuthService.getMe(adminId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_NOT_FOUND);
        }

        @Test
        @DisplayName("아이디와 로그인 아이디와 이름을 돌려준다")
        void returnsIdLoginIdAndName() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.of(adminAccount()));

            AdminMeResponse response = adminAuthService.getMe(adminId);

            assertThat(response.id()).isEqualTo(adminId);
            assertThat(response.loginId()).isEqualTo(AdminAccountFixture.LOGIN_ID);
            assertThat(response.name()).isEqualTo(AdminAccountFixture.NAME);
        }
    }
}
