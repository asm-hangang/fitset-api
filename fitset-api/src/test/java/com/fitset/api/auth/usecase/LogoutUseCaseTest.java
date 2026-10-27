package com.fitset.api.auth.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.api.auth.service.AuthTokenService;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseTest {

    @Mock
    AuthTokenService authTokenService;

    @Mock
    PushTokenRepository pushTokenRepository;

    @InjectMocks
    LogoutUseCase logoutUseCase;

    @Nested
    class 사용자는_로그아웃할_수_있다 {

        @Test
        void 로그아웃하면_refresh_토큰을_폐기하고_푸시_토큰을_모두_지운다() {
            UUID userId = UUID.randomUUID();

            logoutUseCase.execute(new LogoutUseCase.Input(userId));

            verify(authTokenService).revoke(userId);
            verify(pushTokenRepository).deleteAllByUserId(userId);
        }
    }
}
