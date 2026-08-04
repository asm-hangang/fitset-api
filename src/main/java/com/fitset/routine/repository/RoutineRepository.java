package com.fitset.routine.repository;

import com.fitset.routine.domain.Routine;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineRepository extends JpaRepository<Routine, UUID> {

    List<Routine> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);
}
