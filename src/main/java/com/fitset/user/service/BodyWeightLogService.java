package com.fitset.user.service;

import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.dto.BodyWeightLogCreateRequest;
import com.fitset.user.dto.BodyWeightLogResponse;
import com.fitset.user.implement.BodyWeightLogReader;
import com.fitset.user.repository.BodyWeightLogRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BodyWeightLogService {

    private final BodyWeightLogReader bodyWeightLogReader;
    private final BodyWeightLogRepository bodyWeightLogRepository;

    @Transactional
    public BodyWeightLogResponse createLog(UUID userId, BodyWeightLogCreateRequest request) {
        BodyWeightLog log = BodyWeightLog.create(userId, request.weightKg(), request.measuredAt());

        return BodyWeightLogResponse.from(bodyWeightLogRepository.save(log));
    }

    public List<BodyWeightLogResponse> getLogs(UUID userId) {
        return bodyWeightLogReader.readAllOwnedBy(userId).stream()
                .map(BodyWeightLogResponse::from)
                .toList();
    }

    @Transactional
    public void deleteLog(UUID userId, UUID bodyWeightLogId) {
        BodyWeightLog log = bodyWeightLogReader.read(bodyWeightLogId);
        log.verifyOwner(userId);

        bodyWeightLogRepository.delete(log);
    }
}
