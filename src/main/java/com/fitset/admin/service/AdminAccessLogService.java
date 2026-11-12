package com.fitset.admin.service;

import com.fitset.admin.domain.AdminAccessLog;
import com.fitset.admin.domain.AdminAccount;
import com.fitset.admin.domain.MetricsPeriod;
import com.fitset.admin.dto.AccessLogListResponse;
import com.fitset.admin.repository.AdminAccessLogRepository;
import com.fitset.admin.repository.AdminAccountRepository;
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
            @Nullable UUID adminId,
            LocalDate from,
            LocalDate to,
            PageQuery pageQuery
    ) {
        MetricsPeriod period = MetricsPeriod.between(from, to);
        Slice<AdminAccessLog> accessLogs = adminAccessLogRepository.findPageInPeriod(
                adminId, period.startInclusive(), period.endExclusive(), pageQuery.toPageRequest());

        List<UUID> adminIds = accessLogs.getContent().stream().map(AdminAccessLog::getAdminId).distinct().toList();
        List<AdminAccount> admins = adminAccountRepository.findAllByIdIn(adminIds);

        return AccessLogListResponse.of(accessLogs, admins);
    }

    @Transactional
    public void record(UUID adminId, String method, String uri, int status, String ipAddress) {
        adminAccessLogRepository.save(new AdminAccessLog(adminId, method, uri, status, ipAddress));
    }
}
