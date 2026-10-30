package com.fitset.api.auth.login;

import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.core.domain.appconfig.AppConfig;
import com.fitset.core.domain.appconfig.AppConfigRepository;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.RegisteredUser;
import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.consent.UserConsents;
import com.fitset.core.domain.auth.token.AppleToken;
import com.fitset.core.domain.auth.token.AppleTokenRepository;
import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.infra.oauth.AppleTokenClient;
import com.fitset.core.infra.oauth.SocialIdentityVerifier;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LoginUseCase {

    private static final String TOKEN_TYPE = "Bearer";

    private final SocialIdentityVerifier socialIdentityVerifier;
    private final AppleTokenClient appleTokenClient;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserConsentRepository userConsentRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final TokenIssueService tokenIssueService;
    private final AppConfigRepository appConfigRepository;

    public record Input(
            String provider,
            String providerToken,
            @Nullable String authorizationCode,
            @Nullable Consent consent
    ) {

        public record Consent(
                String version,
                boolean ageOver14,
                boolean terms,
                boolean sensitiveHealth,
                boolean analytics
        ) {
        }
    }

    public record Output(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn,
            boolean isNewUser,
            boolean hasProfile,
            boolean consentRequired,
            User user
    ) {

        public record User(
                UUID id,
                String provider,
                String email
        ) {
        }
    }

    @Transactional
    public Output execute(Input input) {
        AuthProvider provider = AuthProvider.from(input.provider());
        SocialIdentity identity = socialIdentityVerifier.verify(provider, input.providerToken());
        AppConfig appConfig = appConfigRepository.getCurrent();
        RegisteredUser registeredUser = findOrRegister(provider, identity, input.consent(), appConfig);
        UUID userId = registeredUser.userId();

        saveAppleTokenIfPresent(provider, input.authorizationCode(), userId);

        AuthToken token = tokenIssueService.issue(userId);
        boolean hasProfile = userProfileRepository.existsByUserId(userId);
        boolean consentRequired = isConsentRequired(userId, appConfig);

        return toOutput(token, registeredUser, hasProfile, consentRequired);
    }

    private void saveAppleTokenIfPresent(AuthProvider provider, @Nullable String authorizationCode, UUID userId) {
        appleTokenClient.exchange(provider, authorizationCode)
                .ifPresent(refreshToken -> saveAppleToken(userId, refreshToken));
    }

    private boolean isConsentRequired(UUID userId, AppConfig appConfig) {
        UserConsents latestConsents = latestConsentsOf(userId);
        return latestConsents.requiresAgreementTo(appConfig.getConsentVersion());
    }

    private UserConsents latestConsentsOf(UUID userId) {
        List<UserConsent> latest = userConsentRepository.findLatestByUserId(userId);
        return new UserConsents(latest);
    }

    private Output toOutput(
            AuthToken token, RegisteredUser registeredUser, boolean hasProfile, boolean consentRequired) {
        SocialUser user = registeredUser.user();
        return new Output(
                TOKEN_TYPE,
                token.accessToken(),
                token.refreshToken(),
                token.accessTokenExpiresIn(),
                registeredUser.isNew(),
                hasProfile,
                consentRequired,
                new Output.User(user.getId(), user.getProvider().name(), user.getEmail()));
    }

    private RegisteredUser findOrRegister(
            AuthProvider provider, SocialIdentity identity, Input.@Nullable Consent consent, AppConfig appConfig) {
        return userRepository.findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, consent, appConfig), true));
    }

    private SocialUser register(
            AuthProvider provider, SocialIdentity identity, Input.@Nullable Consent consent, AppConfig appConfig) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        appConfig.verifyCurrentConsentVersion(consent.version());

        SocialUser user = userRepository.save(new SocialUser(provider, identity.providerUserId(), identity.email()));
        UserConsents consents = UserConsents.of(user.getId(), consent.version(),
                consent.ageOver14(), consent.terms(), consent.sensitiveHealth(), consent.analytics());
        userConsentRepository.saveAll(consents.values());

        return user;
    }

    private void saveAppleToken(UUID userId, String refreshToken) {
        appleTokenRepository.findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken);
    }
}
