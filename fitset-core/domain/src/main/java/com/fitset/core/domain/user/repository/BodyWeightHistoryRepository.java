package com.fitset.core.domain.user.repository;

import com.fitset.core.domain.user.BodyWeightHistory;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface BodyWeightHistoryRepository extends Repository<BodyWeightHistory, UUID> {

    List<BodyWeightHistory> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightHistory> findById(UUID id);

    Optional<BodyWeightHistory> findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
            UUID userId,
            Instant measuredAt
    );

    Optional<BodyWeightHistory> findFirstByUserIdOrderByMeasuredAtAsc(UUID userId);

    BodyWeightHistory save(BodyWeightHistory bodyWeightHistory);

    void delete(BodyWeightHistory bodyWeightHistory);

    void deleteAllByUserId(UUID userId);
}
