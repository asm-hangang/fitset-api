package com.fitset.core.user.repository;

import com.fitset.core.user.domain.BodyWeightHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BodyWeightHistoryRepository extends JpaRepository<BodyWeightHistory, UUID> {

    List<BodyWeightHistory> findAllByUserIdOrderByMeasuredAtDesc(UUID userId);

    void deleteAllByUserId(UUID userId);
}
