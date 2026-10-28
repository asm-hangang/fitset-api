package com.fitset.api.user.body;

import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteBodyWeightHistoryUseCase {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public record Input(
            UUID loginUserId,
            UUID bodyWeightHistoryId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.getById(input.bodyWeightHistoryId());
        bodyWeightHistory.verifyOwner(input.loginUserId());

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
