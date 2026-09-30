package com.fitset.report.repository;

import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportTargetType;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ReportRepository extends Repository<Report, UUID> {

    boolean existsByReporterIdAndTargetTypeAndTargetId(UUID reporterId, ReportTargetType targetType, UUID targetId);

    Report save(Report report);
}
