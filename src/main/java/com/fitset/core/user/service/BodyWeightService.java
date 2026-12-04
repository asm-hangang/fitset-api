package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BodyWeightService {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            UUID loginUserId, CreateBodyWeightHistoryRequest request) {
        BodyWeightHistory history = bodyWeightHistoryRepository.save(request.toBodyWeightHistory(loginUserId));

        return CreateBodyWeightHistoryResponse.from(history);
    }

    @Transactional(readOnly = true)
    public BodyWeightHistoryListResponse getBodyWeightHistories(UUID loginUserId) {
        List<BodyWeightHistory> histories =
                bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId);

        return BodyWeightHistoryListResponse.from(histories);
    }

    @Transactional(readOnly = true)
    public @Nullable BigDecimal findWeightAt(UUID userId, Instant measuredAt) {
        return bodyWeightHistoryRepository
                .findFirstByUserIdAndMeasuredAtLessThanEqualOrderByMeasuredAtDesc(userId, measuredAt)
                .or(() -> bodyWeightHistoryRepository.findFirstByUserIdOrderByMeasuredAtAsc(userId))
                .map(BodyWeightHistory::getWeight)
                .orElse(null);
    }

    @Transactional
    public void deleteBodyWeightHistory(UUID loginUserId, UUID bodyWeightHistoryId) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.getById(bodyWeightHistoryId);
        bodyWeightHistory.verifyOwner(loginUserId);

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
