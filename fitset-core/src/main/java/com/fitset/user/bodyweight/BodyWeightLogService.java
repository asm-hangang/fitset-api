package com.fitset.user.bodyweight;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BodyWeightLogService {

    private final BodyWeightLogRepository bodyWeightLogRepository;

    @Transactional
    public BodyWeightLogResponse createLog(UUID userId, BodyWeightLogCreateRequest request) {
        BodyWeightLog log = BodyWeightLog.create(userId, request.weightKg(), request.measuredAt());
        return BodyWeightLogResponse.from(bodyWeightLogRepository.save(log));
    }

    public List<BodyWeightLogResponse> getLogs(UUID userId) {
        return bodyWeightLogRepository.findAllByUserIdOrderByMeasuredAtDesc(userId).stream()
                .map(BodyWeightLogResponse::from)
                .toList();
    }

    @Transactional
    public void deleteLog(UUID userId, UUID bodyWeightLogId) {
        BodyWeightLog log = bodyWeightLogRepository.findById(bodyWeightLogId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
        log.verifyOwner(userId);
        bodyWeightLogRepository.delete(log);
    }
}
