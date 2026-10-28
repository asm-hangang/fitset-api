package com.fitset.api.user.usecase;

import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteBodyWeightHistoryUseCase {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public record Input(
            UUID loginUserId,
            UUID bodyWeightHistoryId
    ) {
    }

    public void execute(Input input) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.getById(input.bodyWeightHistoryId());
        bodyWeightHistory.verifyOwner(input.loginUserId());

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
