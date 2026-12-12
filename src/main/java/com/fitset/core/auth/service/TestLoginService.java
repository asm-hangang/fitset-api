package com.fitset.core.auth.service;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.RefreshToken;
import com.fitset.core.auth.domain.SocialUser;
import com.fitset.core.auth.dto.TokenResponse;
import com.fitset.core.auth.infra.TestLoginProperties;
import com.fitset.core.auth.repository.RefreshTokenRepository;
import com.fitset.core.auth.repository.UserRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import com.fitset.global.security.token.RefreshTokenGenerator;
import java.time.Instant;
import java.util.UUID;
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
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final RefreshTokenGenerator refreshTokenGenerator;

    @Transactional
    public TokenResponse login(@Nullable String key) {
        if (!testLoginProperties.matchesKey(key)) {
            throw new FitsetClientErrorException(ClientErrorCode.UNAUTHORIZED);
        }

        SocialUser user = getByProviderAndProviderUserId(AuthProvider.KAKAO, testLoginProperties.providerUserId());
        String accessToken = jwtProvider.createAccessToken(user.getId());
        String refreshToken = issueRefreshToken(user.getId());

        return new TokenResponse(accessToken, refreshToken, jwtProvider.getAccessTokenTtlSeconds());
    }

    private String issueRefreshToken(UUID userId) {
        String tokenValue = refreshTokenGenerator.generate();
        Instant expiresAt = refreshTokenGenerator.expiresAt();

        refreshTokenRepository
                .findByUserId(userId)
                .ifPresentOrElse(
                        entity -> entity.apply(tokenValue, expiresAt),
                        () -> refreshTokenRepository.save(new RefreshToken(userId, tokenValue, expiresAt)));

        return tokenValue;
    }

    private SocialUser getByProviderAndProviderUserId(AuthProvider provider, String providerUserId) {
        return userRepository
                .findByProviderAndProviderUserId(provider, providerUserId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }
}
