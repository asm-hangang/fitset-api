package com.fitset.auth.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.component.AuthTokenManager;
import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.AuthToken;
import com.fitset.auth.domain.SocialUser;
import com.fitset.auth.domain.TestLoginProperties;
import com.fitset.auth.repository.UserRepository;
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
    private final AuthTokenManager authTokenManager;

    @Transactional
    public AuthToken login() {
        SocialUser user = userRepository
                .findByProviderAndProviderUserId(AuthProvider.KAKAO, testLoginProperties.providerUserId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
        return authTokenManager.issue(user.getId());
    }
}
