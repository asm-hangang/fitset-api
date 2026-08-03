package com.fitset.auth.service;

import com.fitset.auth.dto.LoginRequest;
import com.fitset.auth.dto.LoginResponse;
import com.fitset.auth.dto.TokenRefreshRequest;
import com.fitset.auth.dto.TokenResponse;
import com.fitset.auth.oauth.OAuthTokenVerifier;
import com.fitset.auth.repository.RefreshTokenRepository;
import com.fitset.auth.token.JwtProvider;
import com.fitset.user.service.UserService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증 유스케이스 조율: 소셜 로그인/가입, 액세스 토큰 재발급(회전), 로그아웃(refresh 무효화).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final List<OAuthTokenVerifier> tokenVerifiers;
    private final UserService userService;
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 소셜 로그인/가입 및 토큰 발급");
    }

    @Transactional
    public TokenResponse refresh(TokenRefreshRequest request) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 액세스 토큰 재발급(회전)");
    }

    @Transactional
    public void logout(UUID userId) {
        throw new UnsupportedOperationException("TODO(#20): 미구현 - 로그아웃(refresh 무효화)");
    }
}
