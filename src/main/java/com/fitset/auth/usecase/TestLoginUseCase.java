package com.fitset.auth.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
import com.fitset.auth.service.AuthTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Profile("dev")
@Component
@RequiredArgsConstructor
@Transactional
public class TestLoginUseCase {

    private final TestLoginProperties testLoginProperties;
    private final UserRepository userRepository;
    private final AuthTokenService authTokenService;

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

    public Output execute() {
        SocialUser user = userRepository
                .findByProviderAndProviderUserId(AuthProvider.KAKAO, testLoginProperties.providerUserId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));

        return Output.of(authTokenService.issue(user.getId()));
    }
}
