package com.fitset.auth.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.admin.dto.AdminLoginRequest;
import com.fitset.admin.dto.AdminResponse;
import com.fitset.admin.dto.AdminTokenResponse;
import com.fitset.auth.domain.AdminAccount;
import com.fitset.auth.jwt.JwtProvider;
import com.fitset.auth.repository.AdminAccountRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAuthService {

    private final AdminAccountRepository adminAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public AdminTokenResponse login(AdminLoginRequest request) {
        AdminAccount admin = adminAccountRepository.findByLoginId(request.loginId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
        admin.verifyPassword(request.password(), passwordEncoder);

        return AdminTokenResponse.of(
                jwtProvider.createAdminAccessToken(admin.getId()), jwtProvider.getAdminAccessTokenTtlSeconds());
    }

    public AdminResponse getAdmin(UUID adminId) {
        AdminAccount admin = adminAccountRepository.findById(adminId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_NOT_FOUND));

        return AdminResponse.of(admin);
    }
}
