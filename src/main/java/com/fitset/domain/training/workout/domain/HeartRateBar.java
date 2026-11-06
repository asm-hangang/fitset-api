package com.fitset.domain.training.workout.domain;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;

public record HeartRateBar(
        int min,
        int max
) {

    public static final int MAX_BPM = 250;

    public HeartRateBar {
        verifyRange(min, max);
    }

    private static void verifyRange(int min, int max) {
        if (min <= 0 || max > MAX_BPM || min > max) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
