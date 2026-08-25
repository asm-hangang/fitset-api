package com.fitset.user.bodyweight;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.bodyweight.domain.BodyWeightHistory;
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
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }

    public List<BodyWeightHistory> readAllOwnedBy(UUID userId) {
        return bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(userId);
    }
}
