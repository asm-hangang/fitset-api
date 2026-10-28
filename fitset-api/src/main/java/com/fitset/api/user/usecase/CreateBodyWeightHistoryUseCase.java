package com.fitset.api.user.usecase;

import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateBodyWeightHistoryUseCase {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public record Input(
            UUID loginUserId,
            BigDecimal weight,
            Instant measuredAt
    ) {
    }

    public record Output(
            UUID bodyWeightHistoryId
    ) {
    }

    public Output execute(Input input) {
        BodyWeightHistory history = bodyWeightHistoryRepository.save(
                new BodyWeightHistory(input.loginUserId(), input.weight(), input.measuredAt()));

        return new Output(history.getId());
    }
}
