package com.fitset.user.service;

import com.fitset.common.Implement;
import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.repository.BodyWeightLogRepository;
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
