package com.fitset.admin.auth;

import com.fitset.core.domain.auth.admin.AdminAccessLog;
import com.fitset.core.domain.auth.admin.AdminAccessLogRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAccessLogService {

    private final AdminAccessLogRepository adminAccessLogRepository;

    @Transactional
    public void record(UUID adminId, String method, String uri, int status, String ipAddress) {
        adminAccessLogRepository.save(new AdminAccessLog(adminId, method, uri, status, ipAddress));
    }
}
