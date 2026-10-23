package com.fitset.auth.service;

import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.component.SocialIdentityVerifier;
import com.fitset.auth.component.UserRegistrar;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.ConsentProperties;
import com.fitset.auth.domain.LoginResult;
import com.fitset.auth.domain.RegisteredUser;
import com.fitset.auth.domain.SocialIdentity;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.repository.UserConsentRepository;
import com.fitset.notification.repository.PushTokenRepository;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final SocialIdentityVerifier socialIdentityVerifier;
    private final UserRegistrar userRegistrar;
    private final UserProfileRepository userProfileRepository;
    private final AuthTokenManager authTokenManager;
    private final PushTokenRepository pushTokenRepository;
    private final UserConsentRepository userConsentRepository;
    private final ConsentProperties consentProperties;

    @Transactional
    public LoginResult login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        SocialIdentity socialIdentity = socialIdentityVerifier.verify(provider, request.providerToken());
        RegisteredUser registeredUser = userRegistrar.findOrRegister(
                provider, socialIdentity.providerUserId(), socialIdentity.email(), request.consent());
        UUID userId = registeredUser.user().getId();
        AuthToken token = authTokenManager.issue(userId);

        return new LoginResult(
                registeredUser,
                token,
                userProfileRepository.existsByUserId(userId),
                !userConsentRepository.existsByUserIdAndVersion(userId, consentProperties.version()));
    }

    @Transactional
    public AuthToken refresh(TokenRefreshRequest request) {
        return authTokenManager.reissue(request.refreshToken());
    }

    @Transactional
    public void logout(UUID loginUserId) {
        authTokenManager.revoke(loginUserId);
        pushTokenRepository.deleteAllByUserId(loginUserId);
    }
}
