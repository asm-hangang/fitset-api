package com.fitset.core.domain.workout;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;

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
