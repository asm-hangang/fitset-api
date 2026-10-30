package com.fitset.admin.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.admin.auth.dto.AdminLoginRequest;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.infra.jwt.JwtProvider;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) AdminAccountRepository adminAccountRepository;
    @Mock JwtProvider jwtProvider;

    AdminAuthService adminAuthService;

    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adminAuthService = new AdminAuthService(
                adminAccountRepository, AdminAccountFixture.PASSWORD_ENCODER, jwtProvider);
    }

    private AdminAccount 관리자() {
        AdminAccount admin = AdminAccountFixture.admin();
        ReflectionTestUtils.setField(admin, "id", adminId);

        return admin;
    }

    @Nested
    class 관리자는_아이디와_비밀번호로_로그인할_수_있다 {

        private AdminLoginResponse 로그인(String password) {
            return adminAuthService.login(new AdminLoginRequest(AdminAccountFixture.LOGIN_ID, password));
        }

        @Test
        void 없는_아이디면_ADMIN_LOGIN_FAILED_예외() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 로그인(AdminAccountFixture.PASSWORD))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
        }

        @Test
        void 비밀번호가_다르면_ADMIN_LOGIN_FAILED_예외이고_토큰을_발급하지_않는다() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID))
                    .willReturn(Optional.of(관리자()));

            assertThatThrownBy(() -> 로그인("wrong-password"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
            verify(jwtProvider, never()).createAdminAccessToken(any());
        }

        @Test
        void 비밀번호가_맞으면_Bearer_액세스_토큰을_발급한다() {
            given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID))
                    .willReturn(Optional.of(관리자()));
            given(jwtProvider.createAdminAccessToken(adminId)).willReturn("admin-jwt");
            given(jwtProvider.getAdminAccessTokenTtlSeconds()).willReturn(3600L);

            AdminLoginResponse response = 로그인(AdminAccountFixture.PASSWORD);

            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.accessToken()).isEqualTo("admin-jwt");
            assertThat(response.accessTokenExpiresIn()).isEqualTo(3600L);
        }
    }

    @Nested
    class 관리자는_내_정보를_조회할_수_있다 {

        @Test
        void 존재하지_않는_관리자면_ADMIN_NOT_FOUND_예외() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminAuthService.getMe(adminId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_NOT_FOUND);
        }

        @Test
        void 아이디와_로그인_아이디와_이름을_돌려준다() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.of(관리자()));

            AdminMeResponse response = adminAuthService.getMe(adminId);

            assertThat(response.id()).isEqualTo(adminId);
            assertThat(response.loginId()).isEqualTo(AdminAccountFixture.LOGIN_ID);
            assertThat(response.name()).isEqualTo(AdminAccountFixture.NAME);
        }
    }
}
