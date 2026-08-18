package com.fitset.routine.repository;

import com.fitset.common.DataAccess;
import com.fitset.routine.domain.Routine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface RoutineRepository extends Repository<Routine, UUID> {

    List<Routine> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);

    Optional<Routine> findById(UUID id);

    boolean existsById(UUID id);

    Routine save(Routine routine);

    void delete(Routine routine);

    void flush();
}
