package com.fitset.api.auth.login;

import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.api.config.TestLoginProperties;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.token.AuthToken;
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

    private static final String TOKEN_TYPE = "Bearer";

    private final TestLoginProperties testLoginProperties;
    private final UserRepository userRepository;
    private final TokenIssueService tokenIssueService;

    public record Output(
            String tokenType,
            String accessToken,
            String refreshToken,
            long accessTokenExpiresIn
    ) {
    }

    public Output execute() {
        SocialUser user = userRepository
                .findByProviderAndProviderUserId(AuthProvider.KAKAO, testLoginProperties.providerUserId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
        AuthToken token = tokenIssueService.issue(user.getId());

        return new Output(TOKEN_TYPE, token.accessToken(), token.refreshToken(), token.accessTokenExpiresIn());
    }
}
