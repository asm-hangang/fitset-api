package com.fitset.api.auth.login;

import com.fitset.api.auth.login.dto.TokenResponse;
import com.fitset.api.auth.login.service.TokenIssueService;
import com.fitset.api.config.TestLoginProperties;
import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import com.fitset.core.domain.auth.account.UserRepository;
import com.fitset.core.domain.auth.token.AuthToken;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Profile("dev")
@Service
@RequiredArgsConstructor
public class TestLoginService {

    private final TestLoginProperties testLoginProperties;
    private final UserRepository userRepository;
    private final TokenIssueService tokenIssueService;

    @Transactional
    public TokenResponse login() {
        SocialUser user = userRepository.getByProviderAndProviderUserId(
                AuthProvider.KAKAO, testLoginProperties.providerUserId());

        AuthToken token = tokenIssueService.issue(user.getId());

        return TokenResponse.from(token);
    }
}
