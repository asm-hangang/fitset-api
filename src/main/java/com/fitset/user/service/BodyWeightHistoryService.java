package com.fitset.user.service;

import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.dto.BodyWeightHistoryCreateRequest;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.implement.BodyWeightHistoryReader;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BodyWeightHistoryService {

    private final BodyWeightHistoryReader bodyWeightHistoryReader;
    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional
    public BodyWeightHistoryResponse createHistory(UUID userId, BodyWeightHistoryCreateRequest request) {
        BodyWeightHistory log = BodyWeightHistory.create(userId, request.weightKg(), request.measuredAt());

        return BodyWeightHistoryResponse.from(bodyWeightHistoryRepository.save(log));
    }

    public List<BodyWeightHistoryResponse> getLogs(UUID userId) {
        return bodyWeightHistoryReader.readAllOwnedBy(userId).stream()
                .map(BodyWeightHistoryResponse::from)
                .toList();
    }

    @Transactional
    public void deleteHistory(UUID userId, UUID bodyWeightHistoryId) {
        BodyWeightHistory log = bodyWeightHistoryReader.read(bodyWeightHistoryId);
        log.verifyOwner(userId);

        bodyWeightHistoryRepository.delete(log);
    }
}
