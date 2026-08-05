package com.fitset.auth.service;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.token.JwtProvider;
import com.fitset.auth.token.RefreshTokenGenerator;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.service.UserProfileService;
import com.fitset.user.service.UserService;
import java.time.Instant;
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
    private final UserService userService;
    private final UserProfileService userProfileService;
    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        if (request.agreedToPrivacyPolicy() == null || !request.agreedToPrivacyPolicy()) {
            throw new BusinessException(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }

        SocialUser social = verifierFor(provider).verify(request.providerToken());
        UserSummary user = userService.findOrCreate(
                provider.name(), social.providerUserId(), social.email());

        String accessToken = jwtProvider.createAccessToken(user.id());
        String refreshToken = refreshTokenGenerator.generate();
        saveOrRotateRefreshToken(user.id(), refreshToken);

        return LoginResponse.from(TOKEN_TYPE, accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds(),
                user, userProfileService.existsByUserId(user.id()));
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshToken stored = refreshTokenRepository.findByTokenValue(request.refreshToken())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        stored.validateNotExpired(Instant.now());

        UUID userId = stored.getUserId();
        String accessToken = jwtProvider.createAccessToken(userId);
        String refreshToken = refreshTokenGenerator.generate();
        stored.rotate(refreshToken, refreshTokenGenerator.expiresAt());

        return TokenResponse.from(TOKEN_TYPE, accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public void logout(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    private OAuthTokenVerifier verifierFor(AuthProvider provider) {
        return tokenVerifiers.stream()
                .filter(verifier -> verifier.supports(provider))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_PROVIDER_UNSUPPORTED));
    }

    private void saveOrRotateRefreshToken(UUID userId, String tokenValue) {
        Instant expiresAt = refreshTokenGenerator.expiresAt();
        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                token -> token.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.issue(userId, tokenValue, expiresAt)));
    }
}
