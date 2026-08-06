package com.fitset.user.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.dto.BodyWeightLogCreateRequest;
import com.fitset.user.dto.BodyWeightLogResponse;
import com.fitset.user.repository.BodyWeightLogRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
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

    // 다른 도메인이 체중 원본을 필요로 할 때 쓰는 내부 조회. 최신 1건은 프로필의 현재 체중으로 쓰인다.
    public Optional<BodyWeightLog> getLatestLogEntity(UUID userId) {
        return bodyWeightLogRepository.findFirstByUserIdOrderByMeasuredAtDesc(userId);
    }

    public List<BodyWeightLog> getLogEntities(UUID userId, Instant fromInclusive, Instant toExclusive, int limit) {
        return bodyWeightLogRepository
                .findAllByUserIdAndMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtDesc(
                        userId, fromInclusive, toExclusive, Limit.of(limit));
    }

    @Transactional
    public void deleteLog(UUID userId, UUID bodyWeightLogId) {
        BodyWeightLog log = bodyWeightLogRepository.findById(bodyWeightLogId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
        log.verifyOwner(userId);
        bodyWeightLogRepository.delete(log);
    }
}
