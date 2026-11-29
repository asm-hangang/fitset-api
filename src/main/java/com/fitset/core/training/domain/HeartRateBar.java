package com.fitset.core.training.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;

public record HeartRateBar(int min, int max) {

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
