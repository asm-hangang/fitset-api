package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.AuthProvider;
import com.fitset.user.RegisteredUser;
import com.fitset.user.UserRegistrar;
import com.fitset.user.profile.UserProfileReader;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final SocialUserReader socialUserReader;
    private final UserRegistrar userRegistrar;
    private final UserProfileReader userProfileReader;
    private final AuthTokenManager authTokenManager;

    @Transactional
    public LoginResponse login(@Valid LoginRequest request) {
        validatePrivacyConsent(request);

        AuthProvider provider = AuthProvider.from(request.provider());
        SocialUser socialUser = socialUserReader.read(provider, request.providerToken());
        RegisteredUser registeredUser = userRegistrar.findOrRegister(
                provider, socialUser.providerUserId(), socialUser.email());
        AuthToken token = authTokenManager.issue(registeredUser.user().getId());

        return createLoginResponse(registeredUser, token);
    }

    @Transactional
    public TokenResponse refresh(@Valid TokenRefreshRequest request) {
        AuthToken token = authTokenManager.reissue(request.refreshToken());

        return TokenResponse.from(TOKEN_TYPE, token.accessToken(), token.refreshToken(),
                token.accessTokenExpiresIn());
    }

    @Transactional
    public void logout(UUID userId) {
        authTokenManager.revoke(userId);
    }

    private void validatePrivacyConsent(@Valid LoginRequest request) {
        if (!Boolean.TRUE.equals(request.agreedToPrivacyPolicy())) {
            throw new BusinessException(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }
    }

    private LoginResponse createLoginResponse(RegisteredUser registeredUser, AuthToken token) {
        return LoginResponse.from(TOKEN_TYPE, token.accessToken(), token.refreshToken(),
                token.accessTokenExpiresIn(), registeredUser.user(), registeredUser.isNew(),
                userProfileReader.exists(registeredUser.user().getId()));
    }
}
