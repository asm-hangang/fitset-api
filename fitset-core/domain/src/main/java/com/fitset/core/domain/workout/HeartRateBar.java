package com.fitset.core.domain.workout;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;

public record HeartRateBar(
        Integer min,
        Integer max
) {

    public HeartRateBar {
        if (min == null || max == null || min <= 0 || max <= 0) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
