package com.fitset.fixture.report;

import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportTargetType;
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
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUserId);
        em.persist(report);
        em.flush();
        em.clear();

        return report.getId();
    }
}
