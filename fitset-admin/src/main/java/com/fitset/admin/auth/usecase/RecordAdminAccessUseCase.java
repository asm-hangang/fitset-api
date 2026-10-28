package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.admin.AdminAccessLog;
import com.fitset.core.domain.auth.admin.AdminAccessLogRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class RecordAdminAccessUseCase {

    private final AdminAccessLogRepository adminAccessLogRepository;

    public record Input(
            UUID adminId,
            String method,
            String uri,
            int status,
            String ipAddress
    ) {
    }

    @Transactional
    public void execute(Input input) {
        adminAccessLogRepository.save(new AdminAccessLog(
                input.adminId(), input.method(), input.uri(), input.status(), input.ipAddress()));
    }
}
