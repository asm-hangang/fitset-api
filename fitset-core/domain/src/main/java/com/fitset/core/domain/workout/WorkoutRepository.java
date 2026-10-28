package com.fitset.core.domain.workout;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.stats.DailyWorkout;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends Repository<Workout, UUID> {

    Optional<Workout> findById(UUID id);

    Optional<Workout> findByIdAndDeletedAtIsNull(UUID id);

    default Workout getByIdAndDeletedAtIsNull(UUID id) {
        return findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
    }

    @Query("select distinct w from Workout w left join fetch w.exercises where w.id in :ids")
    List<Workout> findAllByIdIn(@Param("ids") Collection<UUID> ids);

    Optional<Workout> findByUserIdAndClientId(UUID userId, UUID clientId);

    long countByUserIdAndDeletedAtIsNull(UUID userId);

    long countByDeletedAtIsNull();

    @Query("""
            select new com.fitset.core.domain.stats.DailyWorkout(
                cast(w.startedAt + 9 hour as LocalDate), count(w), count(distinct w.userId))
            from Workout w
            where w.startedAt >= :since and w.deletedAt is null
            group by cast(w.startedAt + 9 hour as LocalDate)""")
    List<DailyWorkout> findDailyWorkoutsSince(@Param("since") Instant since);

    @Query("select w.startedAt from Workout w where w.userId = :userId and w.deletedAt is null")
    List<Instant> findStartedAtByUserId(UUID userId);

    @Query("""
            select new com.fitset.core.domain.workout.RoutineLastPerformed(w.routineId, max(w.startedAt))
            from Workout w
            where w.routineId in :routineIds and w.deletedAt is null
            group by w.routineId""")
    List<RoutineLastPerformed> findLastPerformedByRoutineIdIn(
            @Param("routineIds") Collection<UUID> routineIds
    );

    Workout save(Workout workout);

    @Modifying
    @Query("update Workout w set w.routineId = null where w.routineId = :routineId")
    void clearRoutineId(@Param("routineId") UUID routineId);

    void deleteAllByUserId(UUID userId);
}
