package com.fitset.workout.repository;

import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.entity.WorkoutEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends Repository<WorkoutEntity, UUID> {

    @Query("""
            select h from WorkoutEntity h
            where h.userId = :userId
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutEntity> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            select h from WorkoutEntity h
            where h.userId = :userId
              and (h.startedAt < :startedAt or (h.startedAt = :startedAt and h.id < :id))
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutEntity> findNextPageByUserId(
            @Param("userId") UUID userId,
            @Param("startedAt") Instant startedAt,
            @Param("id") UUID id,
            Pageable pageable
    );

    @Query("""
            select h from WorkoutEntity h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutEntity> findPageByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive,
            Pageable pageable
    );

    @Query("""
            select h from WorkoutEntity h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
              and (h.startedAt < :startedAt or (h.startedAt = :startedAt and h.id < :id))
            order by h.startedAt desc, h.id desc
            """)
    Slice<WorkoutEntity> findNextPageByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive,
            @Param("startedAt") Instant startedAt,
            @Param("id") UUID id,
            Pageable pageable
    );

    // 날짜 경계는 KST 다. WorkoutMonth 와 같은 기준을 SQL 로 옮긴 것이라 +9 시간이 여기 한 번 더 나온다.
    @Query("""
            select new com.fitset.workout.domain.WorkoutCalendarDay(
                       cast(h.startedAt + 9 hour as LocalDate),
                       cast(count(h) as Integer),
                       cast(sum(h.activeDuration) as Integer))
            from WorkoutEntity h
            where h.userId = :userId
              and h.startedAt >= :startInclusive and h.startedAt < :endExclusive
            group by cast(h.startedAt + 9 hour as LocalDate)
            order by cast(h.startedAt + 9 hour as LocalDate) asc
            """)
    List<WorkoutCalendarDay> findCalendarByUserIdInRange(
            @Param("userId") UUID userId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive
    );

    List<WorkoutEntity> findByUserId(UUID userId);

    Optional<WorkoutEntity> findById(UUID id);

    WorkoutEntity save(WorkoutEntity workout);

    void deleteById(UUID id);
}
