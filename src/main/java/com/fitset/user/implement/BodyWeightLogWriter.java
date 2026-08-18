package com.fitset.user.implement;

import com.fitset.user.domain.BodyWeightLog;
import com.fitset.user.repository.BodyWeightLogRepository;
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
