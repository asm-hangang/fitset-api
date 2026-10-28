package com.fitset.core.domain.auth.admin;

import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccessLogRepository extends Repository<AdminAccessLog, UUID> {

    AdminAccessLog save(AdminAccessLog accessLog);
}
