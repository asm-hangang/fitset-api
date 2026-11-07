package com.fitset.domain.auth.account;

import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.KakaoUnlinkClient;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final UserConsentRepository userConsentRepository;
    private final UserRepository userRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;
    private final AppleTokenClient appleTokenClient;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void withdraw(UUID loginUserId) {
        Optional<SocialUser> user = userRepository.findById(loginUserId);
        Optional<AppleToken> appleToken = appleTokenRepository.findByUserId(loginUserId);

        eventPublisher.publishEvent(new UserWithdrawnEvent(loginUserId));
        refreshTokenRepository.deleteByUserId(loginUserId);
        appleTokenRepository.deleteByUserId(loginUserId);
        userConsentRepository.deleteAllByUserId(loginUserId);
        userRepository.deleteById(loginUserId);

        user.filter(found -> found.getProvider() == AuthProvider.KAKAO)
                .ifPresent(kakaoUser -> kakaoUnlinkClient.unlink(kakaoUser.getProviderUserId()));
        appleToken.ifPresent(token -> appleTokenClient.revoke(token.getRefreshToken()));
    }
}
