package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.dto.TokenRefreshRequest;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.global.event.UserLoggedOutEvent;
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
    public TokenResponse refresh(TokenRefreshRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.getByTokenValue(request.refreshToken());
        refreshToken.verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.apply(rotated, refreshTokenGenerator.expiresAt());
        String accessToken = jwtProvider.createAccessToken(refreshToken.getUserId());

        return new TokenResponse(accessToken, rotated, jwtProvider.getAccessTokenTtlSeconds());
    }

    @Transactional
    public void logout(UUID loginUserId) {
        refreshTokenRepository.deleteByUserId(loginUserId);
        eventPublisher.publishEvent(new UserLoggedOutEvent(loginUserId));
    }
}
