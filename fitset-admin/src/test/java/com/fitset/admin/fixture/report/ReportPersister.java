package com.fitset.admin.fixture.report;

import com.fitset.core.domain.fixture.report.ReportFixture;
import com.fitset.core.domain.report.Report;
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
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUserId);
        em.persist(report);
        em.flush();
        em.clear();
        return report.getId();
    }
}
