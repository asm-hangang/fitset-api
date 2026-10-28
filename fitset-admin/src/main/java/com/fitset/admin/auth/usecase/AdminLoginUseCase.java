package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.infra.jwt.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminLoginUseCase {

    private static final String TOKEN_TYPE = "Bearer";

    private final AdminAccountRepository adminAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public record Input(
            String loginId,
            String password
    ) {
    }

    public record Output(
            String tokenType,
            String accessToken,
            long accessTokenExpiresIn
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        AdminAccount admin = adminAccountRepository.getByLoginId(input.loginId());
        admin.verifyPassword(input.password(), passwordEncoder);

        String accessToken = jwtProvider.createAdminAccessToken(admin.getId());

        return new Output(
                TOKEN_TYPE, accessToken, jwtProvider.getAdminAccessTokenTtlSeconds());
    }
}
