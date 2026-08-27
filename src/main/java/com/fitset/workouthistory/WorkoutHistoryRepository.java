package com.fitset.workouthistory;

import com.fitset.workouthistory.domain.WorkoutHistory;
import com.fitset.workouthistory.dto.WorkoutCalendarDayResponse;
import java.time.Instant;
import java.util.List;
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

    @Query("""
            select h from WorkoutHistory h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutHistory> findPageByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive,
            Pageable pageable
    );

    @Query("""
            select h from WorkoutHistory h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
              and (h.startedAt < :startedAt or (h.startedAt = :startedAt and h.id < :id))
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutHistory> findNextPageByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive,
            @Param("startedAt") Instant startedAt,
            @Param("id") UUID id,
            Pageable pageable
    );

    // 날짜 경계는 KST 다. WorkoutMonth 와 같은 기준을 SQL 로 옮긴 것이라 +9 시간이 여기 한 번 더 나온다.
    @Query("""
            select new com.fitset.workouthistory.dto.WorkoutCalendarDayResponse(
                       cast(h.startedAt + 9 hour as LocalDate),
                       cast(count(h) as Integer),
                       cast(sum(h.activeDuration) as Integer))
            from WorkoutHistory h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
            group by cast(h.startedAt + 9 hour as LocalDate)
            order by cast(h.startedAt + 9 hour as LocalDate) asc
            """)
    List<WorkoutCalendarDayResponse> findCalendarByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive
    );

    Optional<WorkoutHistory> findById(UUID id);

    WorkoutHistory save(WorkoutHistory workoutHistory);

    void delete(WorkoutHistory workoutHistory);

    void flush();
}
