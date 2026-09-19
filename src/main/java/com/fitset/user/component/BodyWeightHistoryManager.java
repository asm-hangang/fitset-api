package com.fitset.user.component;

import com.fitset.user.domain.NewBodyWeightHistory;
import com.fitset.user.entity.BodyWeightHistoryEntity;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BodyWeightHistoryManager {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public UUID save(NewBodyWeightHistory newBodyWeightHistory) {
        BodyWeightHistoryEntity entity = bodyWeightHistoryRepository.save(new BodyWeightHistoryEntity(
                newBodyWeightHistory.userId(), newBodyWeightHistory.weight(), newBodyWeightHistory.measuredAt()));

        return entity.getId();
    }

    public void delete(UUID bodyWeightHistoryId) {
        bodyWeightHistoryRepository.deleteById(bodyWeightHistoryId);
    }
}
