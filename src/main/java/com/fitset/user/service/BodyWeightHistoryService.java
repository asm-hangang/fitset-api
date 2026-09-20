package com.fitset.user.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.CreateBodyWeightHistoryRequest;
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

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public List<BodyWeightHistoryResponse> getBodyWeightHistories(UUID loginUserId) {
        return BodyWeightHistoryResponse.ofAll(
                bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(loginUserId));
    }

    @Transactional
    public UUID createBodyWeightHistory(UUID loginUserId, CreateBodyWeightHistoryRequest request) {
        return bodyWeightHistoryRepository.save(request.toBodyWeightHistory(loginUserId)).getId();
    }

    @Transactional
    public void deleteBodyWeightHistory(UUID loginUserId, UUID bodyWeightHistoryId) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.findById(bodyWeightHistoryId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
        bodyWeightHistory.verifyOwner(loginUserId);

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
