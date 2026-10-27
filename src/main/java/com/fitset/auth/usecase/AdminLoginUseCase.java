package com.fitset.auth.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.auth.domain.AdminAccount;
import com.fitset.auth.jwt.JwtProvider;
import com.fitset.auth.repository.AdminAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminLoginUseCase {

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

        private static final String TOKEN_TYPE = "Bearer";

        public static Output of(String accessToken, long accessTokenExpiresIn) {
            return new Output(TOKEN_TYPE, accessToken, accessTokenExpiresIn);
        }
    }

    public Output execute(Input input) {
        AdminAccount admin = adminAccountRepository.findByLoginId(input.loginId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
        admin.verifyPassword(input.password(), passwordEncoder);

        return Output.of(jwtProvider.createAdminAccessToken(admin.getId()), jwtProvider.getAdminAccessTokenTtlSeconds());
    }
}
