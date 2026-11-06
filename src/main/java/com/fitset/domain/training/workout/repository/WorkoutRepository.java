package com.fitset.domain.training.workout.repository;

import com.fitset.domain.training.workout.domain.RoutineLastPerformed;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends JpaRepository<Workout, UUID> {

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

    @Query("select w.startedAt from Workout w where w.userId = :userId and w.deletedAt is null")
    List<Instant> findStartedAtByUserId(UUID userId);

    @Query("""
            select new com.fitset.domain.training.workout.domain.RoutineLastPerformed(w.routineId, max(w.startedAt))
            from Workout w
            where w.routineId in :routineIds and w.deletedAt is null
            group by w.routineId""")
    List<RoutineLastPerformed> findLastPerformedByRoutineIdIn(
            @Param("routineIds") Collection<UUID> routineIds
    );

    List<Workout> findAllByRoutineId(UUID routineId);

    void deleteAllByUserId(UUID userId);
}
