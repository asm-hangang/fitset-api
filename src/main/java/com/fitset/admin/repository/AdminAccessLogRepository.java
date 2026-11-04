package com.fitset.admin.repository;

import com.fitset.admin.domain.AdminAccessLog;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccessLogRepository extends JpaRepository<AdminAccessLog, UUID> {
}
