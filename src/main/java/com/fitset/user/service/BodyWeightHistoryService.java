package com.fitset.user.service;

import com.fitset.user.component.BodyWeightHistoryManager;
import com.fitset.user.component.BodyWeightHistoryReader;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.domain.NewBodyWeightHistory;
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
    private final BodyWeightHistoryManager bodyWeightHistoryManager;

    public List<BodyWeightHistory> getBodyWeightHistories(UUID loginUserId) {
        return bodyWeightHistoryReader.readAllOwnedBy(loginUserId);
    }

    @Transactional
    public UUID createBodyWeightHistory(NewBodyWeightHistory newBodyWeightHistory) {
        return bodyWeightHistoryManager.save(newBodyWeightHistory);
    }

    @Transactional
    public void deleteBodyWeightHistory(UUID loginUserId, UUID bodyWeightHistoryId) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryReader.read(bodyWeightHistoryId);
        bodyWeightHistory.verifyOwner(loginUserId);

        bodyWeightHistoryManager.delete(bodyWeightHistory.id());
    }
}
