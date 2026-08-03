package com.fitset.auth.service;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.dto.UserSummaryResponse;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.token.JwtProvider;
import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.dto.UserSummary;
import com.fitset.user.service.UserService;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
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
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AuthProvider provider = AuthProvider.from(request.provider());
        if (request.agreedToPrivacyPolicy() == null || !request.agreedToPrivacyPolicy()) {
            throw new BusinessException(ErrorCode.PRIVACY_CONSENT_REQUIRED);
        }

        SocialUser social = verifierFor(provider).verify(request.providerToken());
        UserSummary user = userService.findOrCreate(
                provider.name().toLowerCase(Locale.ROOT), social.providerUserId(), social.email());

        String accessToken = jwtProvider.createAccessToken(user.id());
        String refreshToken = jwtProvider.createRefreshToken(user.id());
        saveOrRotateRefreshToken(user.id(), refreshToken);

        return new LoginResponse(TOKEN_TYPE, accessToken, refreshToken,
                jwtProvider.getAccessTokenTtlSeconds(), user.isNewUser(), UserSummaryResponse.from(user));
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshToken stored = refreshTokenRepository.findByTokenValue(request.refreshToken())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        if (stored.isExpired(Instant.now())) {
            throw new BusinessException(ErrorCode.AUTH_REFRESH_TOKEN_EXPIRED);
        }

        UUID userId = stored.getUserId();
        String accessToken = jwtProvider.createAccessToken(userId);
        String refreshToken = jwtProvider.createRefreshToken(userId);
        stored.rotate(refreshToken, jwtProvider.getRefreshTokenExpiresAt());

        return new TokenResponse(TOKEN_TYPE, accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds());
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
        Instant expiresAt = jwtProvider.getRefreshTokenExpiresAt();
        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                token -> token.rotate(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(RefreshToken.issue(userId, tokenValue, expiresAt)));
    }
}
