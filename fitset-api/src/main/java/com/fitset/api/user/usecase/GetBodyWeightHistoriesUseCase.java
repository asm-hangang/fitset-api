package com.fitset.api.user.usecase;

import com.fitset.api.user.usecase.mapper.GetBodyWeightHistoriesMapper;
import com.fitset.core.domain.user.BodyWeightHistory;
import com.fitset.core.domain.user.repository.BodyWeightHistoryRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetBodyWeightHistoriesUseCase {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;

    public record Input(
            UUID loginUserId
    ) {
    }

    public record Output(
            List<BodyWeightHistory> items
    ) {

        public record BodyWeightHistory(
                UUID id,
                BigDecimal weight,
                Instant measuredAt
        ) {
        }
    }

    public Output execute(Input input) {
        List<BodyWeightHistory> histories =
                bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(input.loginUserId());

        return GetBodyWeightHistoriesMapper.toOutput(histories);
    }
}
