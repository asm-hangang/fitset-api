package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.infra.jwt.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

    public Output execute(Input input) {
        AdminAccount admin = adminAccountRepository.findByLoginId(input.loginId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
        admin.verifyPassword(input.password(), passwordEncoder);
        String accessToken = jwtProvider.createAdminAccessToken(admin.getId());

        return new Output(
                TOKEN_TYPE, accessToken, jwtProvider.getAdminAccessTokenTtlSeconds());
    }
}
