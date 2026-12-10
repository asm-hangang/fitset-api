package com.fitset.core.user.repository;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BodyWeightHistoryRepository extends JpaRepository<BodyWeightHistory, UUID> {

    List<BodyWeightHistory> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    default BodyWeightHistory getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }

    void deleteAllByUserId(UUID userId);
}
