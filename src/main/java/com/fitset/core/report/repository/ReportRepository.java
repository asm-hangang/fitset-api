package com.fitset.core.report.repository;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    @Query("""
            select r from Report r
            where (:status is null or r.status = :status)
              and (:targetUserId is null or r.targetUserId = :targetUserId)
            order by r.createdAt desc, r.id desc""")
    Slice<Report> findPageByStatusAndTargetUserId(
            @Param("status") @Nullable ReportStatus status,
            @Param("targetUserId") @Nullable UUID targetUserId,
            Pageable pageable
    );

    default Report getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.REPORT_NOT_FOUND));
    }

    List<Report> findAllByTargetTypeAndTargetIdAndStatus(
            ReportTargetType targetType,
            UUID targetId,
            ReportStatus status
    );

    long countByStatus(ReportStatus status);

    long countByTargetUserId(UUID targetUserId);

    boolean existsByReporterIdAndTargetTypeAndTargetId(UUID reporterId, ReportTargetType targetType, UUID targetId);

    void deleteAllByCreatedAtBefore(Instant before);
}
