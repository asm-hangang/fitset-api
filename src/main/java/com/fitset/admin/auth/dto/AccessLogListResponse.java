package com.fitset.admin.auth.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.auth.domain.AdminAccessLog;
import com.fitset.admin.auth.domain.AdminAccount;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record AccessLogListResponse(
        List<AccessLogResponse> items,
        boolean hasNext
) {

    public record AccessLogResponse(
            UUID id,
            UUID adminId,
            @Nullable String adminLoginId,
            @Nullable String adminName,
            String method,
            String uri,
            int status,
            @Nullable String ipAddress,
            Instant createdAt
    ) {
    }

    public static AccessLogListResponse of(Slice<AdminAccessLog> accessLogs, List<AdminAccount> admins) {
        Map<UUID, AdminAccount> adminById = admins.stream().collect(toMap(AdminAccount::getId, identity()));

        return new AccessLogListResponse(
                accessLogs.getContent().stream()
                        .map(accessLog -> toAccessLog(accessLog, adminById.get(accessLog.getAdminId())))
                        .toList(),
                accessLogs.hasNext());
    }

    private static AccessLogResponse toAccessLog(AdminAccessLog accessLog, @Nullable AdminAccount admin) {
        return new AccessLogResponse(
                accessLog.getId(),
                accessLog.getAdminId(),
                admin == null ? null : admin.getLoginId(),
                admin == null ? null : admin.getName(),
                accessLog.getMethod(),
                accessLog.getUri(),
                accessLog.getStatus(),
                accessLog.getIpAddress(),
                accessLog.getCreatedAt());
    }
}
