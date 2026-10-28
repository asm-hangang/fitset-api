package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.AdminAccessLog;
import com.fitset.core.domain.auth.repository.AdminAccessLogRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class RecordAdminAccessUseCase {

    private final AdminAccessLogRepository adminAccessLogRepository;

    public record Input(
            UUID adminId,
            String method,
            String uri,
            int status,
            String ipAddress
    ) {

        public AdminAccessLog toAccessLog() {
            return new AdminAccessLog(adminId, method, uri, status, ipAddress);
        }
    }

    public void execute(Input input) {
        adminAccessLogRepository.save(input.toAccessLog());
    }
}
