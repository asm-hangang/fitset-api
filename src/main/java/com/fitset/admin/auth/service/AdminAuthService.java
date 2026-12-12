package com.fitset.admin.auth.service;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.dto.AdminLoginRequest;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import com.fitset.global.security.token.JwtProvider;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminAccountRepository adminAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional(noRollbackFor = FitsetClientErrorException.class)
    public AdminLoginResponse login(AdminLoginRequest request) {
        AdminAccount admin = getByLoginId(request.loginId());
        admin.login(request.password(), passwordEncoder, Instant.now());

        String accessToken = jwtProvider.createAdminAccessToken(admin.getId());

        return new AdminLoginResponse(accessToken, jwtProvider.getAdminAccessTokenTtlSeconds());
    }

    @Transactional(readOnly = true)
    public AdminMeResponse getMe(UUID adminId) {
        AdminAccount admin = requireAdminAccount(adminId);

        return AdminMeResponse.from(admin);
    }

    private AdminAccount requireAdminAccount(UUID id) {
        return adminAccountRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_NOT_FOUND));
    }

    private AdminAccount getByLoginId(String loginId) {
        return adminAccountRepository
                .findByLoginId(loginId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
    }
}
