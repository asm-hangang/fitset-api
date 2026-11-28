package com.fitset.core.training.repository;

import com.fitset.core.training.domain.Routine;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineRepository extends JpaRepository<Routine, UUID> {

    Optional<Routine> findByIdAndDeletedAtIsNull(UUID id);

    default Routine getByIdAndDeletedAtIsNull(UUID id) {
        return findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
    }

    Optional<Routine> findByUserIdAndClientId(UUID userId, UUID clientId);

    boolean existsByIdAndDeletedAtIsNull(UUID id);

    default void verifyExistsByIdAndDeletedAtIsNull(UUID id) {
        if (!existsByIdAndDeletedAtIsNull(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND);
        }
    }

    List<Routine> findAllByIdIn(Collection<UUID> ids);

    Slice<Routine> findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(UUID userId, Pageable pageable);

    Slice<Routine> findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
            UUID userId,
            Instant updatedSince,
            Pageable pageable
    );

    void deleteAllByUserId(UUID userId);
}
