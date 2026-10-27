package com.fitset.auth.usecase;

import com.fitset.auth.domain.AdminAccessLog;
import com.fitset.auth.repository.AdminAccessLogRepository;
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
            int status
    ) {

        public AdminAccessLog toAccessLog() {
            return new AdminAccessLog(adminId, method, uri, status);
        }
    }

    public void execute(Input input) {
        adminAccessLogRepository.save(input.toAccessLog());
    }
}
