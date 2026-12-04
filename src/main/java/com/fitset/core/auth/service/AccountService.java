package com.fitset.core.auth.service;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.auth.domain.AppleToken;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.domain.WithdrawnExternalAccount;
import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.infra.AppleTokenClient;
import com.fitset.core.auth.infra.KakaoUnlinkClient;
import com.fitset.core.auth.infra.OAuthTokenVerifiers;
import com.fitset.core.auth.repository.AppleTokenRepository;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserConsentRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.global.common.PageQuery;
import com.fitset.global.event.UserWithdrawnEvent;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final OAuthTokenVerifiers oauthTokenVerifiers;
    private final AppleTokenClient appleTokenClient;
    private final UserRepository userRepository;
    private final UserConsentRepository userConsentRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final MeterRegistry meterRegistry;
    private final RefreshTokenRepository refreshTokenRepository;
    private final KakaoUnlinkClient kakaoUnlinkClient;
    private final ApplicationEventPublisher eventPublisher;

    public SocialIdentity verifyOAuth(AuthProvider provider, String providerToken) {
        return oauthTokenVerifiers.verify(provider, providerToken);
    }

    @Transactional(readOnly = true)
    public Slice<SocialUser> getUserPage(@Nullable String keyword, PageQuery pageQuery) {
        return userRepository.findPageByKeyword(keyword, pageQuery.toPageRequest());
    }

    @Transactional(readOnly = true)
    public SocialUser getById(UUID userId) {
        return userRepository.getById(userId);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return userRepository.count();
    }

    @Transactional
    public RegisteredUser loginOrRegister(
            AuthProvider provider, SocialIdentity identity, @Nullable ConsentRequest consent, AppConfig appConfig) {
        RegisteredUser registeredUser = userRepository
                .findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, consent, appConfig), true));

        if (registeredUser.isNew()) {
            meterRegistry.counter("fitset.account.created").increment();
        }

        return registeredUser;
    }

    public Optional<String> exchangeAppleToken(AuthProvider provider, @Nullable String authorizationCode) {
        return appleTokenClient.exchange(provider, authorizationCode);
    }

    @Transactional
    public void saveAppleToken(UUID userId, String refreshToken) {
        appleTokenRepository
                .findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken);
    }

    @Transactional
    public WithdrawnExternalAccount deleteAccount(UUID loginUserId) {
        SocialUser user = userRepository.findById(loginUserId).orElse(null);
        AppleToken appleToken = appleTokenRepository.findByUserId(loginUserId).orElse(null);

        eventPublisher.publishEvent(new UserWithdrawnEvent(loginUserId));
        refreshTokenRepository.deleteByUserId(loginUserId);
        appleTokenRepository.deleteByUserId(loginUserId);
        userConsentRepository.deleteAllByUserId(loginUserId);
        userRepository.deleteById(loginUserId);

        return WithdrawnExternalAccount.of(user, appleToken);
    }

    public void unlinkExternalAccount(WithdrawnExternalAccount externalAccount) {
        if (externalAccount.kakaoProviderUserId() != null) {
            kakaoUnlinkClient.unlink(externalAccount.kakaoProviderUserId());
        }
        if (externalAccount.appleRefreshToken() != null) {
            appleTokenClient.revoke(externalAccount.appleRefreshToken());
        }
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
