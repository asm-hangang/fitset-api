package com.fitset.core.training.repository;

import com.fitset.core.training.domain.Routine;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RoutineRepository extends JpaRepository<Routine, UUID> {

    @Query("select distinct r from Routine r left join fetch r.exercises where r.id = ?1 and r.deletedAt is null")
    Optional<Routine> findWithExercisesByIdAndDeletedAtIsNull(UUID id);

    Optional<Routine> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Routine> findByUserIdAndClientId(UUID userId, UUID clientId);

    boolean existsByIdAndDeletedAtIsNull(UUID id);

    List<Routine> findAllByIdIn(Collection<UUID> ids);

    @Query("select r from Routine r where r.userId = ?1 and r.deletedAt is null order by r.updatedAt desc,r.id desc")
    Slice<Routine> findActivePage(UUID userId, Pageable pageable);

    @Query("select r from Routine r where r.userId = ?1 and r.updatedAt > ?2 order by r.updatedAt asc,r.id asc")
    Slice<Routine> findChangesSince(UUID userId, Instant updatedSince, Pageable pageable);

    void deleteAllByUserId(UUID userId);
}
