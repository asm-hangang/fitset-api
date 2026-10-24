package com.fitset.auth.service;

import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.RefreshToken;
import com.fitset.auth.jwt.JwtProvider;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import com.fitset.auth.jwt.RefreshTokenGenerator;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthTokenService {

    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthToken issue(UUID userId) {
        return new AuthToken(
                jwtProvider.createAccessToken(userId),
                issueRefreshToken(userId),
                jwtProvider.getAccessTokenTtlSeconds());
    }

    public AuthToken reissue(String refreshTokenValue) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenValue(refreshTokenValue)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        refreshToken.verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.apply(rotated, refreshTokenGenerator.expiresAt());

        return new AuthToken(
                jwtProvider.createAccessToken(refreshToken.getUserId()),
                rotated,
                jwtProvider.getAccessTokenTtlSeconds());
    }

    public void revoke(UUID userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository.findByUserId(userId).ifPresentOrElse(
                entity -> entity.apply(tokenValue, expiresAt),
                () -> refreshTokenRepository.save(new RefreshToken(userId, tokenValue, expiresAt)));

        return tokenValue;
    }
}
