package com.fitset.core.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.notification.domain.PushMessage;
import com.fitset.core.notification.domain.PushToken;
import com.fitset.core.notification.dto.RegisterPushTokenRequest;
import com.fitset.core.notification.infra.FcmClient;
import com.fitset.core.notification.repository.PushTokenRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("푸시 서비스")
class PushServiceTest {

    private static final String TOKEN = "fcm-token";

    @Mock
    PushTokenRepository pushTokenRepository;

    @Mock
    FcmClient fcmClient;

    @InjectMocks
    PushService pushService;

    @Nested
    @DisplayName("푸시 토큰을 등록할 때")
    class RegisterPushToken {

        private final UUID loginUserId = UUID.randomUUID();

        @Test
        @DisplayName("처음 보는 토큰이면 본인 것으로 저장한다")
        void savesAsMineWhenNewToken() {
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.empty());

            pushService.registerPushToken(loginUserId, new RegisterPushTokenRequest(TOKEN));

            ArgumentCaptor<PushToken> captor = ArgumentCaptor.forClass(PushToken.class);
            verify(pushTokenRepository).save(captor.capture());
            assertThat(captor.getValue().getUserId()).isEqualTo(loginUserId);
            assertThat(captor.getValue().getToken()).isEqualTo(TOKEN);
        }

        @Test
        @DisplayName("같은 토큰이 다른 사용자에게 있으면 본인에게 옮기고 새로 저장하지 않는다")
        void movesTokenWithoutSavingWhenOwnedByOther() {
            UUID previousOwner = UUID.randomUUID();
            PushToken existing = new PushToken(previousOwner, TOKEN);
            given(pushTokenRepository.findByToken(TOKEN)).willReturn(Optional.of(existing));

            pushService.registerPushToken(loginUserId, new RegisterPushTokenRequest(TOKEN));

            assertThat(existing.getUserId()).isEqualTo(loginUserId);
            verify(pushTokenRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("푸시를 전송할 때")
    class Send {

        @Test
        @DisplayName("FCM 클라이언트에 위임하고 무효 토큰 목록을 돌려준다")
        void delegatesToFcmClient() {
            PushMessage message = new PushMessage("제목", "본문", Map.of("type", "FOLLOW"));
            given(fcmClient.send(List.of("alive", "dead"), "제목", "본문", Map.of("type", "FOLLOW")))
                    .willReturn(List.of("dead"));

            List<String> invalidTokens = pushService.send(List.of("alive", "dead"), message);

            assertThat(invalidTokens).containsExactly("dead");
        }
    }

    @Nested
    @DisplayName("푸시 토큰을 지울 때")
    class DeletePushTokens {

        @Test
        @DisplayName("로그아웃하거나 탈퇴한 사용자의 푸시 토큰을 모두 지운다")
        void deletesAllTokensOfUser() {
            UUID userId = UUID.randomUUID();

            pushService.deletePushTokens(userId);

            verify(pushTokenRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("무효 토큰 목록을 지운다")
        void deletesInvalidTokens() {
            pushService.deleteTokens(List.of("dead"));

            verify(pushTokenRepository).deleteAllByTokenIn(List.of("dead"));
        }
    }
}
