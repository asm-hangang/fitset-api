package com.fitset.core.auth.facade;

import com.fitset.core.app.domain.AppConfig;
import com.fitset.core.app.service.AppConfigService;
import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RegisteredUser;
import com.fitset.core.auth.domain.UserConsents;
import com.fitset.core.auth.dto.LoginRequest;
import com.fitset.core.auth.dto.LoginResponse;
import com.fitset.core.auth.service.AccountService;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.core.auth.service.TokenService;
import com.fitset.core.user.service.ProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AccountFacade {

    private final AccountService accountService;
    private final ConsentService consentService;
    private final TokenService tokenService;
    private final AppConfigService appConfigService;
    private final ProfileService profileService;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AppConfig appConfig = appConfigService.getCurrentConfig();
        RegisteredUser registeredUser = accountService.login(request, appConfig);
        UUID userId = registeredUser.userId();

        AuthToken token = tokenService.issue(userId);
        boolean hasProfile = profileService.existsByUserId(userId);
        UserConsents latestConsents = consentService.getLatestConsents(userId);
        boolean consentRequired = latestConsents.requiresAgreementTo(appConfig.getConsentVersion());

        return LoginResponse.of(token, registeredUser, hasProfile, consentRequired);
    }
}
