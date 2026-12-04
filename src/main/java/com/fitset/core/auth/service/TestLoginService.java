package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.infra.TestLoginProperties;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Profile("dev")
@Service
@RequiredArgsConstructor
public class TestLoginService {

    private final TestLoginProperties testLoginProperties;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public SocialUser authenticate(@Nullable String key) {
        if (!testLoginProperties.matchesKey(key)) {
            throw new FitsetClientErrorException(ClientErrorCode.UNAUTHORIZED);
        }

        return userRepository.getByProviderAndProviderUserId(AuthProvider.KAKAO, testLoginProperties.providerUserId());
    }
}
