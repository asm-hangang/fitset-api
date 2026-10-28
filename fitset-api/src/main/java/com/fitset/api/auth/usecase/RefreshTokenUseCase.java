package com.fitset.api.auth.usecase;

import com.fitset.core.domain.auth.RefreshToken;
import com.fitset.core.domain.auth.repository.RefreshTokenRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.jwt.JwtProvider;
import com.fitset.core.infra.jwt.RefreshTokenGenerator;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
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

    public Output execute(Input input) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenValue(input.refreshToken())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID));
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
