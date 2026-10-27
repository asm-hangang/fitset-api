package com.fitset.api.notification.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.notification.PushToken;
import com.fitset.core.domain.notification.repository.PushTokenRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegisterPushTokenUseCaseTest {

    private static final String TOKEN = "fcm-token";

    @Mock PushTokenRepository pushTokenRepository;
    @InjectMocks RegisterPushTokenUseCase registerPushTokenUseCase;

    private final UUID loginUserId = UUID.randomUUID();

    @Nested
    class 사용자는_기기의_푸시_토큰을_등록할_수_있다 {

        @Test
        void 처음_보는_토큰이면_본인_것으로_저장한다() {
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.empty());

            registerPushTokenUseCase.execute(new RegisterPushTokenUseCase.Input(loginUserId, TOKEN));

            ArgumentCaptor<PushToken> captor = ArgumentCaptor.forClass(PushToken.class);
            verify(pushTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getToken()).isEqualTo(TOKEN);
        }

        @Test
        void 같은_토큰이_다른_사용자에게_있으면_본인에게_옮기고_새로_저장하지_않는다() {
            UUID previousOwner = UUID.randomUUID();
            PushToken existing = new PushToken(previousOwner, TOKEN);
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.of(existing));

            registerPushTokenUseCase.execute(new RegisterPushTokenUseCase.Input(loginUserId, TOKEN));

            assertThat(existing.getUserId()).isEqualTo(loginUserId);
            verify(pushTokenRepository, never()).save(any());
        }
    }
}
