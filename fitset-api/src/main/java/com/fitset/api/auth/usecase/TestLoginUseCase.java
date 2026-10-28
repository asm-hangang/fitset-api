package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.TokenIssueService;
import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.AuthToken;
import com.fitset.core.domain.auth.SocialUser;
import com.fitset.core.domain.auth.TestLoginProperties;
import com.fitset.core.domain.auth.repository.UserRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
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
    private final TokenIssueService tokenIssueService;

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

        return Output.of(tokenIssueService.issue(user.getId()));
    }
}
