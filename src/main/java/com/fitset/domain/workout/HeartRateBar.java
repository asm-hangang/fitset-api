package com.fitset.domain.workout;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;

public record HeartRateBar(
        int min,
        int max
) {

    public HeartRateBar {
        verifyPositive(min, max);
    }

    private static void verifyPositive(int min, int max) {
        if (min <= 0 || max <= 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
