package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.ConsentRecordService;
import com.fitset.api.auth.service.TokenIssueService;
import com.fitset.api.auth.usecase.input.ConsentInput;
import com.fitset.api.auth.usecase.output.UserOutput;
import com.fitset.core.domain.auth.AppleToken;
import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.AuthToken;
import com.fitset.core.infra.consent.ConsentProperties;
import com.fitset.core.domain.auth.RegisteredUser;
import com.fitset.core.domain.auth.SocialIdentity;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.repository.AppleTokenRepository;
import com.fitset.core.domain.auth.repository.UserConsentRepository;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.infra.oauth.AppleTokenClient;
import com.fitset.core.infra.oauth.SocialIdentityVerifier;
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
    private final TokenIssueService tokenIssueService;
    private final ConsentRecordService consentRecordService;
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
                tokenIssueService.issue(userId),
                userProfileRepository.existsByUserId(userId),
                !userConsentRepository.existsByUserIdAndVersion(userId, consentProperties.version()));
    }

    private SocialUser register(AuthProvider provider, SocialIdentity identity, ConsentInput consent) {
        if (consent == null) {
            throw new FitsetClientErrorException(ClientErrorCode.CONSENT_REQUIRED);
        }
        SocialUser user = userRepository.save(new SocialUser(provider, identity.providerUserId(), identity.email()));
        consentRecordService.record(user.getId(), consent);

        return user;
    }
}
