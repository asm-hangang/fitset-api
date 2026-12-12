package com.fitset.core.auth.facade;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.SocialIdentity;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.domain.WithdrawnExternalAccount;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.core.auth.service.TokenService;
import com.fitset.core.user.service.ProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountFacade {

    private final AccountService accountService;
    private final ConsentService consentService;
    private final TokenService tokenService;
    private final AppConfigService appConfigService;
    private final ProfileService profileService;

    public LoginResponse login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        SocialIdentity identity = accountService.verifyOAuth(provider, request.providerToken());

        AppConfig appConfig = appConfigService.getCurrentConfig();
        RegisteredUser registeredUser =
                accountService.loginOrRegister(provider, identity, request.consent(), appConfig);
        UUID userId = registeredUser.userId();

        accountService
                .exchangeAppleToken(provider, request.authorizationCode())
                .ifPresent(refreshToken -> accountService.saveAppleToken(userId, refreshToken));

        AuthToken token = tokenService.issue(userId);
        boolean hasProfile = profileService.existsByUserId(userId);
        UserConsents latestConsents = consentService.getLatestConsents(userId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return LoginResponse.of(token, registeredUser, hasProfile, consentRequired);
    }

    public void withdraw(UUID loginUserId) {
        WithdrawnExternalAccount externalAccount = accountService.deleteAccount(loginUserId);

        accountService.unlinkExternalAccount(externalAccount);
    }
}
