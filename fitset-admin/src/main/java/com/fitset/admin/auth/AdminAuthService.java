package com.fitset.admin.auth;

import com.fitset.admin.auth.dto.AdminLoginRequest;
import com.fitset.admin.auth.dto.AdminLoginResponse;
import com.fitset.admin.auth.dto.AdminMeResponse;
import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import com.fitset.core.infra.jwt.JwtProvider;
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

    @Transactional(readOnly = true)
    public AdminLoginResponse login(AdminLoginRequest request) {
        AdminAccount admin = adminAccountRepository.getByLoginId(request.loginId());
        admin.verifyPassword(request.password(), passwordEncoder);

        String accessToken = jwtProvider.createAdminAccessToken(admin.getId());

        return new AdminLoginResponse(accessToken, jwtProvider.getAdminAccessTokenTtlSeconds());
    }

    @Transactional(readOnly = true)
    public AdminMeResponse getMe(UUID adminId) {
        AdminAccount admin = adminAccountRepository.getById(adminId);

        return AdminMeResponse.from(admin);
    }
}
