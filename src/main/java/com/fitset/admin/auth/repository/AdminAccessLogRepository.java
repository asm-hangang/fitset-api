package com.fitset.admin.auth.repository;

import com.fitset.admin.auth.domain.AdminAccessLog;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminAccessLogRepository extends JpaRepository<AdminAccessLog, UUID> {

    @Query(
            """
            select l from AdminAccessLog l
            where (:adminId is null or l.adminId = :adminId)
              and l.createdAt >= :start and l.createdAt < :end
            order by l.createdAt desc, l.id desc""")
    Slice<AdminAccessLog> findPageInPeriod(
            @Param("adminId") @Nullable UUID adminId,
            @Param("start") Instant start,
            @Param("end") Instant end,
            Pageable pageable);
}
