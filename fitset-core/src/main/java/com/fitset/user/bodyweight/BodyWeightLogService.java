package com.fitset.user.bodyweight;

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
    private final BodyWeightLogWriter bodyWeightLogWriter;

    @Transactional
    public BodyWeightLogResponse createLog(UUID userId, BodyWeightLogCreateRequest request) {
        BodyWeightLog log = BodyWeightLog.create(userId, request.weightKg(), request.measuredAt());

        return BodyWeightLogResponse.from(bodyWeightLogWriter.append(log));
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

        bodyWeightLogWriter.remove(log);
    }
}
