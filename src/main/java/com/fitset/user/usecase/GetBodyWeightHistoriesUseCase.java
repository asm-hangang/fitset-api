package com.fitset.user.usecase;

import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.user.repository.BodyWeightHistoryRepository;
import com.fitset.user.usecase.output.BodyWeightHistoryOutput;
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
            List<BodyWeightHistoryOutput> items
    ) {

        static Output of(List<BodyWeightHistory> histories) {
            return new Output(histories.stream().map(BodyWeightHistoryOutput::of).toList());
        }
    }

    public Output execute(Input input) {
        return Output.of(bodyWeightHistoryRepository.findAllByUserIdOrderByMeasuredAtDesc(input.loginUserId()));
    }
}
