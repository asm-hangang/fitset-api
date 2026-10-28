package com.fitset.core.domain.report;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends Repository<Report, UUID> {

    @Query("""
            select r from Report r
            where :status is null or r.status = :status
            order by r.createdAt desc, r.id desc""")
    Slice<Report> findPageByStatus(@Param("status") @Nullable ReportStatus status, Pageable pageable);

    Optional<Report> findById(UUID id);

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

    Report save(Report report);

    void deleteAllByCreatedAtBefore(Instant before);
}
