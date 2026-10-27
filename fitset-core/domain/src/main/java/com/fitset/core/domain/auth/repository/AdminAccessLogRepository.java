package com.fitset.core.domain.auth.repository;

import com.fitset.core.domain.auth.AdminAccessLog;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccessLogRepository extends Repository<AdminAccessLog, UUID> {

    AdminAccessLog save(AdminAccessLog accessLog);
}
