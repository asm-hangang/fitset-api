package com.fitset.admin.service;

import com.fitset.admin.domain.AdminAccount;
import com.fitset.admin.dto.AdminLoginRequest;
import com.fitset.admin.dto.AdminLoginResponse;
import com.fitset.admin.dto.AdminMeResponse;
import com.fitset.admin.repository.AdminAccountRepository;
import com.fitset.global.security.JwtProvider;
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
