package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistories;
import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.math.BigDecimal;
import java.time.Clock;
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

    private final Clock clock;

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            UUID loginUserId, CreateBodyWeightHistoryRequest request) {
        BodyWeightHistory history =
                bodyWeightHistoryRepository.save(request.toBodyWeightHistory(loginUserId, clock.instant()));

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
        BodyWeightHistories histories =
                new BodyWeightHistories(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(userId));

        return histories.weightAt(measuredAt);
    }

    @Transactional
    public void deleteBodyWeightHistory(UUID loginUserId, UUID bodyWeightHistoryId) {
        BodyWeightHistory bodyWeightHistory = requireBodyWeightHistory(bodyWeightHistoryId);
        bodyWeightHistory.verifyOwner(loginUserId);

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }

    private BodyWeightHistory requireBodyWeightHistory(UUID id) {
        return bodyWeightHistoryRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
    }
}
