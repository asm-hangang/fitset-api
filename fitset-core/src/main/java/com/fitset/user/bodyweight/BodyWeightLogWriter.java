package com.fitset.user.bodyweight;

import com.fitset.common.Implement;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class BodyWeightLogWriter {

    private final BodyWeightLogRepository bodyWeightLogRepository;

    public BodyWeightLog append(BodyWeightLog bodyWeightLog) {
        return bodyWeightLogRepository.save(bodyWeightLog);
    }

    public void remove(BodyWeightLog bodyWeightLog) {
        bodyWeightLogRepository.delete(bodyWeightLog);
    }
}
