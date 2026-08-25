package com.fitset.workouthistory;

import com.fitset.workouthistory.domain.WorkoutHistory;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutHistoryRepository extends Repository<WorkoutHistory, UUID> {

    @Query("""
            select h from WorkoutHistory h
            where h.userId = :userId
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutHistory> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            select h from WorkoutHistory h
            where h.userId = :userId
              and (h.startedAt < :startedAt or (h.startedAt = :startedAt and h.id < :id))
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutHistory> findNextPageByUserId(
            @Param("userId") UUID userId,
            @Param("startedAt") Instant startedAt,
            @Param("id") UUID id,
            Pageable pageable
    );

    Optional<WorkoutHistory> findById(UUID id);

    WorkoutHistory save(WorkoutHistory workoutHistory);

    void delete(WorkoutHistory workoutHistory);

    void flush();
}
