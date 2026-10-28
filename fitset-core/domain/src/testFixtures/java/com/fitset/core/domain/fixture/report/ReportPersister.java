package com.fitset.core.domain.fixture.report;

import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class ReportPersister {

    private ReportPersister() {}

    public static UUID persistReport(
            EntityManager em,
            UUID reporterId,
            ReportTargetType targetType,
            UUID targetId,
            UUID targetUserId
    ) {
        return persistReport(em, reporterId, targetType, targetId, targetUserId, ReportStatus.RECEIVED);
    }

    public static UUID persistReport(
            EntityManager em,
            UUID reporterId,
            ReportTargetType targetType,
            UUID targetId,
            UUID targetUserId,
            ReportStatus status
    ) {
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUserId);
        if (status != ReportStatus.RECEIVED) {
            report.handle(status);
        }
        em.persist(report);
        em.flush();
        em.clear();
        return report.getId();
    }
}
