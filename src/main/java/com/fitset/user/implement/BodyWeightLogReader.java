package com.fitset.user.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.repository.BodyWeightLogRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BodyWeightLogReader {

    private final BodyWeightLogRepository bodyWeightLogRepository;

    public BodyWeightLog read(UUID bodyWeightLogId) {
        return bodyWeightLogRepository.findById(bodyWeightLogId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }

    public List<BodyWeightLog> readAllOwnedBy(UUID userId) {
        return bodyWeightLogRepository.findAllByUserIdOrderByMeasuredAtDesc(userId);
    }
}
