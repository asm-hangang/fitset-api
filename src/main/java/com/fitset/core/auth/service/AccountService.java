package com.fitset.core.auth.service;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.repository.AppConfigRepository;
import com.fitset.core.auth.domain.AppleToken;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.infra.AppleTokenClient;
import com.fitset.core.auth.infra.KakaoUnlinkClient;
import com.fitset.core.auth.infra.OAuthTokenVerifiers;
import com.fitset.core.auth.repository.AppleTokenRepository;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserConsentRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final OAuthTokenVerifiers oauthTokenVerifiers;
    private final AppleTokenClient appleTokenClient;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserConsentRepository userConsentRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final TokenIssuer tokenIssuer;
    private final AppConfigRepository appConfigRepository;
    private final MeterRegistry meterRegistry;
    private final RefreshTokenRepository refreshTokenRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        SocialIdentity identity = oauthTokenVerifiers.verify(provider, request.providerToken());
        AppConfig appConfig = appConfigRepository.getCurrent();
        RegisteredUser registeredUser = userRepository
                .findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, request.consent(), appConfig), true));
        UUID userId = registeredUser.userId();

        appleTokenClient.exchange(provider, request.authorizationCode()).ifPresent(refreshToken -> appleTokenRepository
                .findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken));

        AuthToken token = tokenIssuer.issue(userId);
        boolean hasProfile = userProfileRepository.existsByUserId(userId);
        UserConsents latestConsents = userConsentRepository.findLatestByUserId(userId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());
        if (registeredUser.isNew()) {
            meterRegistry.counter("fitset.account.created").increment();
        }

        return LoginResponse.of(token, registeredUser, hasProfile, consentRequired);
    }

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

    private SocialUser register(
            AuthProvider provider, SocialIdentity identity, @Nullable ConsentRequest consent, AppConfig appConfig) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        appConfig.verifyCurrentConsentVersion(consent.version());

        SocialUser user = userRepository.save(new SocialUser(provider, identity.providerUserId(), identity.email()));
        userConsentRepository.saveAll(consent.toConsents(user.getId()).values());

        return user;
    }
}
