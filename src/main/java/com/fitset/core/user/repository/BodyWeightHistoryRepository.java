package com.fitset.core.user.repository;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BodyWeightHistoryRepository extends JpaRepository<BodyWeightHistory, UUID> {

    List<BodyWeightHistory> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    default BodyWeightHistory getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }

    Optional<BodyWeightHistory> findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(
            UUID userId,
            Instant measuredAt
    );

    Optional<BodyWeightHistory> findFirstByUserIdOrderByMeasuredAtAsc(UUID userId);

    void deleteAllByUserId(UUID userId);
}
