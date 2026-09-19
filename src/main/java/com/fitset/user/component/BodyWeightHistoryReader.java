package com.fitset.user.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.entity.BodyWeightHistoryEntity;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BodyWeightHistoryReader {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public BodyWeightHistory read(UUID bodyWeightHistoryId) {
        return bodyWeightHistoryRepository.findById(bodyWeightHistoryId)
                .map(this::toBodyWeightHistory)
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }

    public List<BodyWeightHistory> readAllOwnedBy(UUID userId) {
        return bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(userId).stream()
                .map(this::toBodyWeightHistory)
                .toList();
    }

    private BodyWeightHistory toBodyWeightHistory(BodyWeightHistoryEntity entity) {
        return new BodyWeightHistory(
                entity.getId(), entity.getUserId(), entity.getWeight(), entity.getMeasuredAt());
    }
}
