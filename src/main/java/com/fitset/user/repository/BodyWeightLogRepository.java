package com.fitset.user.repository;

import com.fitset.common.DataAccess;
import com.fitset.user.domain.BodyWeightLog;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

@DataAccess
public interface BodyWeightLogRepository extends Repository<BodyWeightLog, UUID> {

    List<BodyWeightLog> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    Optional<BodyWeightLog> findById(UUID id);

    BodyWeightLog save(BodyWeightLog bodyWeightLog);

    void delete(BodyWeightLog bodyWeightLog);
}
