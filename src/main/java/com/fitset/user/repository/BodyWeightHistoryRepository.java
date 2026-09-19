package com.fitset.user.repository;

import com.fitset.user.entity.BodyWeightHistoryEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface BodyWeightHistoryRepository extends Repository<BodyWeightHistoryEntity, UUID> {

    List<BodyWeightHistoryEntity> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightHistoryEntity> findById(UUID id);

    BodyWeightHistoryEntity save(BodyWeightHistoryEntity bodyWeightHistory);

    void deleteById(UUID id);
}
