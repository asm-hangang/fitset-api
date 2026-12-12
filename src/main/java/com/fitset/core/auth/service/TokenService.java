package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.dto.TokenRefreshRequest;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.global.event.UserLoggedOutEvent;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public AuthToken issue(UUID userId) {
        String accessToken = jwtProvider.createAccessToken(userId);
        String refreshToken = issueRefreshToken(userId);

        return new AuthToken(accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshToken refreshToken = requireRefreshToken(request.refreshToken());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.rotate(rotated, refreshTokenGenerator.expiresAt(), Instant.now());
        String accessToken = jwtProvider.createAccessToken(refreshToken.getUserId());

        return new TokenResponse(accessToken, rotated, jwtProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public void logout(UUID loginUserId) {
        refreshTokenRepository.deleteByUserId(loginUserId);
        eventPublisher.publishEvent(new UserLoggedOutEvent(loginUserId));
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository
                .findByUserId(userId)
                .ifPresentOrElse(
                        entity -> entity.apply(tokenValue, expiresAt),
                        () -> refreshTokenRepository.save(new RefreshToken(userId, tokenValue, expiresAt)));

        return tokenValue;
    }

    private RefreshToken requireRefreshToken(String tokenValue) {
        return refreshTokenRepository
                .findByTokenValue(tokenValue)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID));
    }
}
