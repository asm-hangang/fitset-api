package com.fitset.user.usecase;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.repository.BodyWeightHistoryRepository;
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
        BodyWeightHistory bodyWeightHistory = bodyWeightHistoryRepository.findById(input.bodyWeightHistoryId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.BODY_WEIGHT_LOG_NOT_FOUND));
        bodyWeightHistory.verifyOwner(input.loginUserId());

        bodyWeightHistoryRepository.delete(bodyWeightHistory);
    }
}
