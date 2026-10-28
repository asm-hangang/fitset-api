package com.fitset.api.auth.login;

import com.fitset.core.domain.auth.token.RefreshToken;
import com.fitset.core.domain.auth.token.RefreshTokenRepository;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RefreshTokenUseCase {

    private static final String TOKEN_TYPE = "Bearer";

    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;
    private final RefreshTokenRepository refreshTokenRepository;

    public record Input(
            String refreshToken
    ) {
    }

    public record Output(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn
    ) {
    }

    @Transactional
    public Output execute(Input input) {
        RefreshToken refreshToken = refreshTokenRepository.getByTokenValue(input.refreshToken());
        refreshToken.verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.apply(rotated, refreshTokenGenerator.expiresAt());
        String accessToken = jwtProvider.createAccessToken(refreshToken.getUserId());

        return new Output(
                TOKEN_TYPE,
                accessToken,
                rotated,
                jwtProvider.getAccessTokenTtlSeconds());
    }
}
