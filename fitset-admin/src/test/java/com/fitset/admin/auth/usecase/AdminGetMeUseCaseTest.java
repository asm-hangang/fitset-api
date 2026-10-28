package com.fitset.admin.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminGetMeUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    AdminAccountRepository adminAccountRepository;

    @InjectMocks
    AdminGetMeUseCase adminGetMeUseCase;

    private final UUID adminId = UUID.randomUUID();

    private AdminAccount 관리자() {
        AdminAccount admin = AdminAccountFixture.admin();
        ReflectionTestUtils.setField(admin, "id", adminId);

        return admin;
    }

    @Nested
    class 관리자는_내_정보를_조회할_수_있다 {

        @Test
        void 존재하지_않는_관리자면_ADMIN_NOT_FOUND_예외() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminGetMeUseCase.execute(new AdminGetMeUseCase.Input(adminId)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.ADMIN_NOT_FOUND);
        }

        @Test
        void 아이디와_로그인_아이디와_이름을_돌려준다() {
            given(adminAccountRepository.findById(adminId)).willReturn(Optional.of(관리자()));

            AdminGetMeUseCase.Output output = adminGetMeUseCase.execute(new AdminGetMeUseCase.Input(adminId));

            assertThat(output.id()).isEqualTo(adminId);
            assertThat(output.loginId()).isEqualTo(AdminAccountFixture.LOGIN_ID);
            assertThat(output.name()).isEqualTo(AdminAccountFixture.NAME);
        }
    }
}
