package com.fitset.workouthistory.repository;

import com.fitset.workouthistory.domain.WorkoutHistory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface WorkoutHistoryRepository extends Repository<WorkoutHistory, UUID> {

    List<WorkoutHistory> findAllByUserIdOrderByStartedAtDesc(UUID userId);

    Optional<WorkoutHistory> findById(UUID id);

    WorkoutHistory save(WorkoutHistory workoutHistory);

    void delete(WorkoutHistory workoutHistory);

    void flush();
}
