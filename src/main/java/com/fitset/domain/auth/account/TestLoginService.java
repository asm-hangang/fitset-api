package com.fitset.domain.auth.account;

import com.fitset.api.dto.TokenResponse;
import com.fitset.domain.auth.token.AuthToken;
import com.fitset.domain.auth.token.TokenIssueService;
import com.fitset.global.config.TestLoginProperties;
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
