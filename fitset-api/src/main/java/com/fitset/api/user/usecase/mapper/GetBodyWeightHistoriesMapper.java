package com.fitset.api.user.usecase.mapper;

import com.fitset.api.user.usecase.GetBodyWeightHistoriesUseCase.Output;
import com.fitset.core.domain.user.BodyWeightHistory;
import java.util.List;

public final class GetBodyWeightHistoriesMapper {

    private GetBodyWeightHistoriesMapper() {
    }

    public static Output toOutput(List<BodyWeightHistory> histories) {
        return new Output(histories.stream()
                .map(history -> new Output.BodyWeightHistory(history.getId(), history.getWeight(), history.getMeasuredAt()))
                .toList());
    }
}
