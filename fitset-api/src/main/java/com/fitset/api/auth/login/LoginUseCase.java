package com.fitset.api.auth.login;

import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.RegisteredUser;
import com.fitset.core.domain.auth.account.SocialIdentity;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.consent.UserConsent;
import com.fitset.core.domain.auth.consent.UserConsentRepository;
import com.fitset.core.domain.auth.token.AppleToken;
import com.fitset.core.domain.auth.token.AppleTokenRepository;
import com.fitset.core.domain.auth.token.AuthToken;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.infra.consent.ConsentProperties;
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
    private final ConsentProperties consentProperties;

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
        RegisteredUser registeredUser = findOrRegister(provider, identity, input.consent());
        UUID userId = registeredUser.user().getId();

        appleTokenClient.exchange(provider, input.authorizationCode())
                .ifPresent(refreshToken -> saveAppleToken(userId, refreshToken));

        AuthToken token = tokenIssueService.issue(userId);

        boolean hasProfile = userProfileRepository.existsByUserId(userId);
        boolean consentRequired = !userConsentRepository.existsByUserIdAndVersion(userId, consentProperties.version());

        return new Output(
                TOKEN_TYPE,
                token.accessToken(),
                token.refreshToken(),
                token.accessTokenExpiresIn(),
                registeredUser.isNew(),
                hasProfile,
                consentRequired,
                new Output.User(
                        userId, registeredUser.user().getProvider().name(), registeredUser.user().getEmail()));
    }

    private RegisteredUser findOrRegister(
            AuthProvider provider, SocialIdentity identity, Input.@Nullable Consent consent) {
        return userRepository.findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, consent), true));
    }

    private SocialUser register(AuthProvider provider, SocialIdentity identity, Input.@Nullable Consent consent) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        verifyCurrentVersion(consent.version());

        SocialUser user = userRepository.save(new SocialUser(provider, identity.providerUserId(), identity.email()));
        List<UserConsent> consents = UserConsent.of(user.getId(), consent.version(),
                consent.ageOver14(), consent.terms(), consent.sensitiveHealth(), consent.analytics());
        userConsentRepository.saveAll(consents);

        return user;
    }

    private void verifyCurrentVersion(String version) {
        if (!consentProperties.isCurrent(version)) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_VERSION_OUTDATED);
        }
    }

    private void saveAppleToken(UUID userId, String refreshToken) {
        appleTokenRepository.findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken);
    }
}
