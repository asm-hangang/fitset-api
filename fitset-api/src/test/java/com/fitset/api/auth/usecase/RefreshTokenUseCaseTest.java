package com.fitset.api.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import com.fitset.api.auth.service.AuthTokenService;
import com.fitset.core.domain.auth.AuthToken;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseTest {

    @Mock
    AuthTokenService authTokenService;

    @InjectMocks
    RefreshTokenUseCase refreshTokenUseCase;

    @Nested
    class 사용자는_액세스_토큰을_재발급받을_수_있다 {

        @Test
        void 저장되지_않은_refresh_토큰이면_AUTH_REFRESH_TOKEN_INVALID_예외() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID))
                    .given(authTokenService).reissue("bad-token");

            assertThatThrownBy(() -> refreshTokenUseCase.execute(new RefreshTokenUseCase.Input("bad-token")))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID);
        }

        @Test
        void 유효하면_새_액세스_토큰과_회전된_refresh_토큰을_Bearer_로_돌려준다() {
            given(authTokenService.reissue("old-refresh")).willReturn(new AuthToken("new-access-jwt", "new-refresh", 900L));

            RefreshTokenUseCase.Output output = refreshTokenUseCase.execute(new RefreshTokenUseCase.Input("old-refresh"));

            assertThat(output.tokenType()).isEqualTo("Bearer");
            assertThat(output.accessToken()).isEqualTo("new-access-jwt");
            assertThat(output.refreshToken()).isEqualTo("new-refresh");
            assertThat(output.accessTokenExpiresIn()).isEqualTo(900L);
        }
    }
}
