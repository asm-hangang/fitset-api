package com.fitset.auth;

import com.fitset.auth.account.AuthProvider;
import com.fitset.auth.account.RegisteredUser;
import com.fitset.auth.account.UserRegistrar;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.social.SocialIdentity;
import com.fitset.auth.social.SocialIdentityVerifier;
import com.fitset.auth.token.AuthToken;
import com.fitset.auth.token.AuthTokenManager;
import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.implement.UserProfileReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final SocialIdentityVerifier socialIdentityVerifier;
    private final UserRegistrar userRegistrar;
    private final UserProfileReader userProfileReader;
    private final AuthTokenManager authTokenManager;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        validatePrivacyConsent(request);

        AuthProvider provider = AuthProvider.from(request.provider());
        SocialIdentity socialIdentity = socialIdentityVerifier.verify(provider, request.providerToken());
        RegisteredUser registeredUser = userRegistrar.findOrRegister(
                provider, socialIdentity.providerUserId(), socialIdentity.email());
        AuthToken token = authTokenManager.issue(registeredUser.user().getId());

        return createLoginResponse(registeredUser, token);
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        AuthToken token = authTokenManager.reissue(request.refreshToken());

        return TokenResponse.from(TOKEN_TYPE, token.accessToken(), token.refreshToken(),
                token.accessTokenExpiresIn());
    }

    @Transactional
    public void logout(UUID userId) {
        authTokenManager.revoke(userId);
    }

    private void validatePrivacyConsent(LoginRequest request) {
        if (!request.agreedToPrivacyPolicy()) {
            throw new BusinessException(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }
    }

    private LoginResponse createLoginResponse(RegisteredUser registeredUser, AuthToken token) {
        return LoginResponse.from(TOKEN_TYPE, token.accessToken(), token.refreshToken(),
                token.accessTokenExpiresIn(), registeredUser.user(), registeredUser.isNew(),
                userProfileReader.exists(registeredUser.user().getId()));
    }
}
