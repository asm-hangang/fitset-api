package com.fitset.domain.auth.account;

import com.fitset.api.dto.ConsentRequest;
import com.fitset.api.dto.LoginRequest;
import com.fitset.api.dto.LoginResponse;
import com.fitset.api.dto.TokenRefreshRequest;
import com.fitset.api.dto.TokenResponse;
import com.fitset.domain.appconfig.AppConfig;
import com.fitset.domain.appconfig.AppConfigRepository;
import com.fitset.domain.auth.consent.UserConsent;
import com.fitset.domain.auth.consent.UserConsentRepository;
import com.fitset.domain.auth.consent.UserConsents;
import com.fitset.domain.auth.token.AppleToken;
import com.fitset.domain.auth.token.AppleTokenRepository;
import com.fitset.domain.auth.token.AuthToken;
import com.fitset.domain.auth.token.RefreshToken;
import com.fitset.domain.auth.token.RefreshTokenRepository;
import com.fitset.domain.auth.token.TokenIssueService;
import com.fitset.domain.notification.PushTokenRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import com.fitset.global.infra.oauth.AppleTokenClient;
import com.fitset.global.infra.oauth.SocialIdentityVerifier;
import com.fitset.global.security.JwtProvider;
import com.fitset.global.security.RefreshTokenGenerator;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final SocialIdentityVerifier socialIdentityVerifier;
    private final AppleTokenClient appleTokenClient;
    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserConsentRepository userConsentRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PushTokenRepository pushTokenRepository;
    private final TokenIssueService tokenIssueService;
    private final AppConfigRepository appConfigRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        SocialIdentity identity = socialIdentityVerifier.verify(provider, request.providerToken());
        AppConfig appConfig = appConfigRepository.getCurrent();
        RegisteredUser registeredUser = findOrRegister(provider, identity, request.consent(), appConfig);
        UUID userId = registeredUser.userId();

        saveAppleTokenIfPresent(provider, request.authorizationCode(), userId);

        AuthToken token = tokenIssueService.issue(userId);
        boolean hasProfile = userProfileRepository.existsByUserId(userId);
        boolean consentRequired = isConsentRequired(userId, appConfig);

        return LoginResponse.of(token, registeredUser, hasProfile, consentRequired);
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.getByTokenValue(request.refreshToken());
        refreshToken.verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.apply(rotated, refreshTokenGenerator.expiresAt());
        String accessToken = jwtProvider.createAccessToken(refreshToken.getUserId());

        return new TokenResponse(accessToken, rotated, jwtProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public void logout(UUID loginUserId) {
        refreshTokenRepository.deleteByUserId(loginUserId);
        pushTokenRepository.deleteAllByUserId(loginUserId);
    }

    private RegisteredUser findOrRegister(
            AuthProvider provider, SocialIdentity identity, @Nullable ConsentRequest consent, AppConfig appConfig) {
        return userRepository.findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, consent, appConfig), true));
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

    private void saveAppleTokenIfPresent(AuthProvider provider, @Nullable String authorizationCode, UUID userId) {
        appleTokenClient.exchange(provider, authorizationCode)
                .ifPresent(refreshToken -> saveAppleToken(userId, refreshToken));
    }

    private void saveAppleToken(UUID userId, String refreshToken) {
        appleTokenRepository.findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken);
    }

    private boolean isConsentRequired(UUID userId, AppConfig appConfig) {
        UserConsents latestConsents = latestConsentsOf(userId);
        return latestConsents.requiresAgreementTo(appConfig.getConsentVersion());
    }

    private UserConsents latestConsentsOf(UUID userId) {
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(userId);
        return new UserConsents(latest);
    }
}
