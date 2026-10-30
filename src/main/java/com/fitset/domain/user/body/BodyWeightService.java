package com.fitset.domain.user.body;

import com.fitset.api.dto.BodyWeightHistoryListResponse;
import com.fitset.api.dto.CreateBodyWeightHistoryRequest;
import com.fitset.api.dto.CreateBodyWeightHistoryResponse;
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
