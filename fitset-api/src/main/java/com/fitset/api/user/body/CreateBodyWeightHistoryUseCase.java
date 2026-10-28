package com.fitset.api.user.body;

import com.fitset.core.domain.user.body.BodyWeightHistory;
import com.fitset.core.domain.user.body.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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

    @Transactional
    public Output execute(Input input) {
        BodyWeightHistory history = bodyWeightHistoryRepository.save(
                new BodyWeightHistory(input.loginUserId(), input.weight(), input.measuredAt()));

        return new Output(history.getId());
    }
}
