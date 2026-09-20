package com.fitset.user.repository;

import com.fitset.user.domain.BodyWeightHistory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface BodyWeightHistoryRepository extends Repository<BodyWeightHistory, UUID> {

    List<BodyWeightHistory> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightHistory> findById(UUID id);

    BodyWeightHistory save(BodyWeightHistory bodyWeightHistory);

    void delete(BodyWeightHistory bodyWeightHistory);
}
