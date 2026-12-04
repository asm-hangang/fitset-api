package com.fitset.core.auth.facade;

import com.fitset.core.auth.domain.AuthToken;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.service.TestLoginService;
import com.fitset.core.auth.service.TokenService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Profile("dev")
@Component
@RequiredArgsConstructor
public class TestLoginFacade {

    private final TestLoginService testLoginService;
    private final TokenService tokenService;

    @Transactional
    public TokenResponse login(@Nullable String key) {
        SocialUser user = testLoginService.authenticate(key);
        AuthToken token = tokenService.issue(user.getId());

        return TokenResponse.from(token);
    }
}
