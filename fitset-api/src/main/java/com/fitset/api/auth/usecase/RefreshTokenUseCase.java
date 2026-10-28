package com.fitset.api.auth.usecase;

import com.fitset.core.domain.auth.AuthToken;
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

        private static final String TOKEN_TYPE = "Bearer";

        static Output of(AuthToken token) {
            return new Output(TOKEN_TYPE, token.accessToken(), token.refreshToken(), token.accessTokenExpiresIn());
        }
    }

    public Output execute(Input input) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenValue(input.refreshToken())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.AUTH_REFRESH_TOKEN_INVALID));
        refreshToken.verifyNotExpired(Instant.now());

        String rotated = refreshTokenGenerator.generate();
        refreshToken.apply(rotated, refreshTokenGenerator.expiresAt());

        return Output.of(new AuthToken(
                jwtProvider.createAccessToken(refreshToken.getUserId()),
                rotated,
                jwtProvider.getAccessTokenTtlSeconds()));
    }
}
