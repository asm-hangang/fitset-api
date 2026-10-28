package com.fitset.admin.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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
class AdminLoginUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AdminAccountRepository adminAccountRepository;

    @Mock
    JwtProvider jwtProvider;

    AdminLoginUseCase adminLoginUseCase;

    private final UUID adminId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adminLoginUseCase = new AdminLoginUseCase(adminAccountRepository, AdminAccountFixture.PASSWORD_ENCODER, jwtProvider);
    }

    private void 관리자_계정이_있다() {
        AdminAccount admin = AdminAccountFixture.admin();
        ReflectionTestUtils.setField(admin, "id", adminId);
        given(adminAccountRepository.findByLoginId(AdminAccountFixture.LOGIN_ID)).willReturn(Optional.of(admin));
    }

    private AdminLoginUseCase.Output 로그인(String password) {
        return adminLoginUseCase.execute(new AdminLoginUseCase.Input(AdminAccountFixture.LOGIN_ID, password));
    }

    @Nested
    class 관리자는_아이디와_비밀번호로_로그인할_수_있다 {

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
            관리자_계정이_있다();

            assertThatThrownBy(() -> 로그인("wrong-password"))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_LOGIN_FAILED);
            verify(jwtProvider, never()).createAdminAccessToken(any());
        }

        @Test
        void 비밀번호가_맞으면_Bearer_액세스_토큰을_발급한다() {
            관리자_계정이_있다();
            given(jwtProvider.createAdminAccessToken(adminId)).willReturn("admin-jwt");
            given(jwtProvider.getAdminAccessTokenTtlSeconds()).willReturn(3600L);

            AdminLoginUseCase.Output output = 로그인(AdminAccountFixture.PASSWORD);

            assertThat(output.tokenType()).isEqualTo("Bearer");
            assertThat(output.accessToken()).isEqualTo("admin-jwt");
            assertThat(output.accessTokenExpiresIn()).isEqualTo(3600L);
        }
    }
}
