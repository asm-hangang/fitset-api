package com.fitset.domain.auth.account;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.fixture.user.UserFixture;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.KakaoUnlinkClient;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("탈퇴 서비스")
class WithdrawalServiceTest {

    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock AppleTokenRepository appleTokenRepository;
    @Mock UserConsentRepository userConsentRepository;
    @Mock UserRepository userRepository;
    @Mock KakaoUnlinkClient kakaoUnlinkClient;
    @Mock AppleTokenClient appleTokenClient;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks WithdrawalService withdrawalService;

    private final UUID userId = UUID.randomUUID();

    @Nested
    @DisplayName("탈퇴할 때")
    class Withdraw {

        @Test
        @DisplayName("탈퇴 이벤트로 다른 영역의 데이터를 지우게 한 다음에 계정을 삭제한다")
        void publishesWithdrawnEventThenDeletesAccount() {
            given(userRepository.findById(userId)).willReturn(Optional.of(UserFixture.userEntity()));

            withdrawalService.withdraw(userId);

            InOrder order = inOrder(eventPublisher, userRepository);
            order.verify(eventPublisher).publishEvent(new UserWithdrawnEvent(userId));
            order.verify(userRepository).deleteById(userId);
            verify(refreshTokenRepository).deleteByUserId(userId);
            verify(appleTokenRepository).deleteByUserId(userId);
            verify(userConsentRepository).deleteAllByUserId(userId);
        }

        @Test
        @DisplayName("카카오 계정이면 카카오 연결도 끊는다")
        void unlinksKakaoWhenKakaoAccount() {
            SocialUser kakaoUser = new SocialUser(AuthProvider.KAKAO, "kakao-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(kakaoUser));

            withdrawalService.withdraw(userId);

            verify(kakaoUnlinkClient).unlink("kakao-123");
        }

        @Test
        @DisplayName("카카오 계정이 아니면 카카오 연결 끊기를 호출하지 않는다")
        void skipsKakaoUnlinkWhenNotKakao() {
            SocialUser appleUser = new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com");
            given(userRepository.findById(userId)).willReturn(Optional.of(appleUser));

            withdrawalService.withdraw(userId);

            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("계정이 이미 없어도 남은 데이터는 지우고 연결 끊기는 하지 않는다")
        void deletesRemainingDataWithoutUnlinkWhenAccountMissing() {
            given(userRepository.findById(userId)).willReturn(Optional.empty());

            withdrawalService.withdraw(userId);

            verify(userRepository).deleteById(userId);
            verify(kakaoUnlinkClient, never()).unlink(any());
        }

        @Test
        @DisplayName("애플 refresh token 을 보관하고 있으면 revoke 하고 지운다")
        void revokesAndDeletesAppleToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.of(new AppleToken(userId, "apple-refresh")));

            withdrawalService.withdraw(userId);

            verify(appleTokenClient).revoke("apple-refresh");
            verify(appleTokenRepository).deleteByUserId(userId);
        }

        @Test
        @DisplayName("보관한 애플 토큰이 없으면 revoke 를 부르지 않는다")
        void skipsAppleRevokeWhenNoToken() {
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(new SocialUser(AuthProvider.APPLE, "apple-123", "user@example.com")));
            given(appleTokenRepository.findByUserId(userId)).willReturn(Optional.empty());

            withdrawalService.withdraw(userId);

            verify(appleTokenClient, never()).revoke(any());
        }
    }
}
