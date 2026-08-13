package com.fitset.user.bodyweight;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface BodyWeightLogRepository extends Repository<BodyWeightLog, UUID> {

    List<BodyWeightLog> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightLog> findById(UUID id);

    BodyWeightLog save(BodyWeightLog bodyWeightLog);

    void delete(BodyWeightLog bodyWeightLog);
}
