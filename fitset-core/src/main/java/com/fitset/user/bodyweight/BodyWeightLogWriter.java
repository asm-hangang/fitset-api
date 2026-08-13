package com.fitset.user.bodyweight;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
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
