package com.fitset.core.user.service;

import com.fitset.core.user.domain.BodyWeightHistory;
import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryRequest;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.core.user.repository.BodyWeightHistoryRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BodyWeightService {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    @Transactional
    public CreateBodyWeightHistoryResponse createBodyWeightHistory(
            UUID loginUserId,
            CreateBodyWeightHistoryRequest request
    ) {
        BodyWeightHistory history = bodyWeightHistoryRepository.save(request.toBodyWeightHistory(loginUserId));

        return CreateBodyWeightHistoryResponse.from(history);
    }

    @Transactional(readOnly = true)
    public BodyWeightHistoryListResponse getBodyWeightHistories(UUID loginUserId) {
        List<BodyWeightHistory> histories =
                bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId);

        return BodyWeightHistoryListResponse.from(histories);
    }

    @Transactional
    public void deleteBodyWeightHistory(UUID loginUserId, UUID bodyWeightHistoryId) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.getById(bodyWeightHistoryId);
        bodyWeightHistory.verifyOwner(loginUserId);

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
