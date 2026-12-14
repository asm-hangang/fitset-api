package com.fitset.core.training.repository;

import com.fitset.core.training.domain.RoutineLastPerformed;
import com.fitset.core.training.domain.Workout;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends JpaRepository<Workout, UUID> {

    @Query("select distinct w from Workout w left join fetch w.exercises where w.id = :id and w.deletedAt is null")
    Optional<Workout> findWithExercisesByIdAndDeletedAtIsNull(@Param("id") UUID id);

    Optional<Workout> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Workout w where w.id = :id and w.deletedAt is null")
    Optional<Workout> findActiveForUpdate(@Param("id") UUID id);

    @Query("select distinct w from Workout w left join fetch w.exercises where w.id in :ids")
    List<Workout> findAllWithExercisesByIdIn(@Param("ids") Collection<UUID> ids);

    Optional<Workout> findByUserIdAndClientId(UUID userId, UUID clientId);

    long countByUserIdAndDeletedAtIsNull(UUID userId);

    long countByDeletedAtIsNull();

    @Query("select w.startedAt from Workout w where w.userId = :userId and w.deletedAt is null")
    List<Instant> findStartedAtByUserId(UUID userId);

    @Query(
            """
            select new com.fitset.core.training.domain.RoutineLastPerformed(w.routineId, max(w.startedAt))
            from Workout w
            where w.userId = :userId and w.routineId in :routineIds and w.deletedAt is null
            group by w.routineId""")
    List<RoutineLastPerformed> findLastPerformedByUserAndRoutines(
            @Param("userId") UUID userId, @Param("routineIds") Collection<UUID> routineIds);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Workout w set w.routineId = null, w.updatedAt = :now where w.routineId = :routineId")
    int unlinkRoutine(@Param("routineId") UUID routineId, @Param("now") Instant now);

    void deleteAllByUserId(UUID userId);
}
