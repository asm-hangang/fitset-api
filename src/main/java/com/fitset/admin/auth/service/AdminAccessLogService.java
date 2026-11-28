package com.fitset.admin.auth.service;

import com.fitset.admin.auth.domain.AdminAccessLog;
import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.dto.AccessLogListResponse;
import com.fitset.admin.auth.repository.AdminAccessLogRepository;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.global.common.PageQuery;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminAccessLogService {

    private final AdminAccessLogRepository adminAccessLogRepository;
    private final AdminAccountRepository adminAccountRepository;

    @Transactional(readOnly = true)
    public AccessLogListResponse getAccessLogs(
            @Nullable UUID adminId, LocalDate from, LocalDate to, PageQuery pageQuery) {
        MetricsPeriod period = MetricsPeriod.between(from, to);
        Slice<AdminAccessLog> accessLogs = adminAccessLogRepository.findPageInPeriod(
                adminId, period.startInclusive(), period.endExclusive(), pageQuery.toPageRequest());

        List<UUID> adminIds = accessLogs.getContent().stream()
                .map(AdminAccessLog::getAdminId)
                .distinct()
                .toList();
        List<AdminAccount> admins = adminAccountRepository.findAllByIdIn(adminIds);

        return AccessLogListResponse.of(accessLogs, admins);
    }

    @Transactional
    public void record(UUID adminId, String method, String uri, int status, String ipAddress) {
        adminAccessLogRepository.save(new AdminAccessLog(adminId, method, uri, status, ipAddress));
    }
}
