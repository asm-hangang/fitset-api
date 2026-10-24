package com.fitset.auth.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.client.AppleTokenClient;
import com.fitset.auth.client.SocialIdentityVerifier;
import com.fitset.auth.domain.AppleToken;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.repository.AppleTokenRepository;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.auth.repository.UserRepository;
import com.fitset.auth.service.AuthTokenService;
import com.fitset.auth.service.ConsentService;
import com.fitset.auth.usecase.input.ConsentInput;
import com.fitset.auth.usecase.output.UserOutput;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class LoginUseCase {

    private final SocialIdentityVerifier socialIdentityVerifier;
    private final AppleTokenClient appleTokenClient;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserConsentRepository userConsentRepository;
    private final AppleTokenRepository appleTokenRepository;
    private final AuthTokenService authTokenService;
    private final ConsentService consentService;
    private final ConsentProperties consentProperties;

    public record Input(
            String provider,
            String providerToken,
            String authorizationCode,
            ConsentInput consent
    ) {
    }

    public record Output(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn,
            boolean isNewUser,
            boolean hasProfile,
            boolean consentRequired,
            UserOutput user
    ) {

        private static final String TOKEN_TYPE = "Bearer";

        static Output of(RegisteredUser registeredUser, AuthToken token, boolean hasProfile, boolean consentRequired) {
            return new Output(
                    TOKEN_TYPE,
                    token.accessToken(),
                    token.refreshToken(),
                    token.accessTokenExpiresIn(),
                    registeredUser.isNew(),
                    hasProfile,
                    consentRequired,
                    UserOutput.of(registeredUser.user()));
        }
    }

    public Output execute(Input input) {
        AuthProvider provider = AuthProvider.from(input.provider());
        SocialIdentity identity = socialIdentityVerifier.verify(provider, input.providerToken());
        RegisteredUser registeredUser = userRepository
                .findByProviderAndProviderUserId(provider, identity.providerUserId())
                .map(user -> new RegisteredUser(user, false))
                .orElseGet(() -> new RegisteredUser(register(provider, identity, input.consent()), true));
        UUID userId = registeredUser.user().getId();
        appleTokenClient.exchange(provider, input.authorizationCode()).ifPresent(refreshToken -> appleTokenRepository
                .findByUserId(userId)
                .orElseGet(() -> appleTokenRepository.save(new AppleToken(userId, refreshToken)))
                .apply(refreshToken));

        return Output.of(
                registeredUser,
                authTokenService.issue(userId),
                userProfileRepository.existsByUserId(userId),
                !userConsentRepository.existsByUserIdAndVersion(userId, consentProperties.version()));
    }

    private SocialUser register(AuthProvider provider, SocialIdentity identity, ConsentInput consent) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        SocialUser user = userRepository.save(new SocialUser(provider, identity.providerUserId(), identity.email()));
        consentService.record(user.getId(), consent);

        return user;
    }
}
