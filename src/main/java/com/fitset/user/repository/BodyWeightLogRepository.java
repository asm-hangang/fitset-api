package com.fitset.user.repository;

import com.fitset.user.domain.BodyWeightLog;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

public interface BodyWeightLogRepository extends Repository<BodyWeightLog, UUID> {

    List<BodyWeightLog> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightLog> findFirstByUserIdOrderByMeasuredAtDesc(UUID userId);

    List<BodyWeightLog> findAllByUserIdAndMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtDesc(
            UUID userId, Instant fromInclusive, Instant toExclusive, Limit limit);

    Optional<BodyWeightLog> findById(UUID id);

    BodyWeightLog save(BodyWeightLog bodyWeightLog);

    void delete(BodyWeightLog bodyWeightLog);
}
