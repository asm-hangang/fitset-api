package com.fitset.core.notification.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.core.notification.service.PushNotificationService;
import com.fitset.core.notification.service.PushService;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PushEventListenerTest {
    @Test
    @DisplayName("로그아웃과 탈퇴 시 해당 사용자의 푸시 토큰을 지운다")
    void deletesPushTokens() {
        var push = mock(PushService.class);
        var listener = new PushEventListener(push, mock(PushNotificationService.class));
        UUID loggedOut = UUID.randomUUID();
        UUID withdrawn = UUID.randomUUID();
        listener.deletePushTokens(new UserLoggedOutEvent(loggedOut));
        listener.deleteAllOf(new UserWithdrawnEvent(withdrawn));
        verify(push).deletePushTokens(loggedOut);
        verify(push).deletePushTokens(withdrawn);
    }
}
