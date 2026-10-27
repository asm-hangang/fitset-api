package com.fitset.auth.repository;

import com.fitset.auth.domain.AdminAccessLog;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccessLogRepository extends Repository<AdminAccessLog, UUID> {

    AdminAccessLog save(AdminAccessLog accessLog);
}
