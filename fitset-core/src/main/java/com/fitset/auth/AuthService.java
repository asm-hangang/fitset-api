package com.fitset.auth;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.User;
import com.fitset.user.UserReader;
import com.fitset.user.UserWriter;
import com.fitset.user.profile.UserProfileReader;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String TOKEN_TYPE = "Bearer";

    private final List<OAuthTokenVerifier> tokenVerifiers;
    private final UserReader userReader;
    private final UserWriter userWriter;
    private final UserProfileReader userProfileReader;
    private final AccessTokenProvider accessTokenProvider;
    private final RefreshTokenManager refreshTokenManager;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        validatePrivacyConsent(request);

        AuthProvider provider = AuthProvider.from(request.provider());
        SocialUser socialUser = verifierFor(provider).verify(request.providerToken());
        LoginUser loginUser = findOrCreateUser(provider, socialUser);
        TokenPair tokenPair = issueTokenPair(loginUser.user().getId());

        return createLoginResponse(loginUser, tokenPair);
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshTokenManager.RotatedToken rotated = refreshTokenManager.rotate(request.refreshToken());
        String accessToken = accessTokenProvider.createAccessToken(rotated.userId());

        return TokenResponse.from(TOKEN_TYPE, accessToken, rotated.tokenValue(),
                accessTokenProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public void logout(UUID userId) {
        refreshTokenManager.revoke(userId);
    }

    private void validatePrivacyConsent(LoginRequest request) {
        if (!Boolean.TRUE.equals(request.agreedToPrivacyPolicy())) {
            throw new BusinessException(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }
    }

    private OAuthTokenVerifier verifierFor(AuthProvider provider) {
        return tokenVerifiers.stream()
                .filter(verifier -> verifier.supports(provider))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED));
    }

    private LoginUser findOrCreateUser(AuthProvider provider, SocialUser socialUser) {
        return userReader.findBySocialAccount(provider.name(), socialUser.providerUserId())
                .map(user -> new LoginUser(user, false))
                .orElseGet(() -> new LoginUser(createUser(provider, socialUser), true));
    }

    private User createUser(AuthProvider provider, SocialUser socialUser) {
        return userWriter.append(
                User.create(provider.name(), socialUser.providerUserId(), socialUser.email()));
    }

    private TokenPair issueTokenPair(UUID userId) {
        return new TokenPair(
                accessTokenProvider.createAccessToken(userId),
                refreshTokenManager.issue(userId));
    }

    private LoginResponse createLoginResponse(LoginUser loginUser, TokenPair tokenPair) {
        User user = loginUser.user();

        return LoginResponse.from(TOKEN_TYPE, tokenPair.accessToken(), tokenPair.refreshToken(),
                accessTokenProvider.getAccessTokenTtlSeconds(), user, loginUser.isNewUser(),
                userProfileReader.exists(user.getId()));
    }

    private record LoginUser(User user, boolean isNewUser) {
    }

    private record TokenPair(String accessToken, String refreshToken) {
    }
}
