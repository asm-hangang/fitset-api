package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.AuthTokenService;
import com.fitset.core.domain.auth.AuthToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class RefreshTokenUseCase {

    private final AuthTokenService authTokenService;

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
        return Output.of(authTokenService.reissue(input.refreshToken()));
    }
}
