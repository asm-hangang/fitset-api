package com.fitset.workout.domain;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import jakarta.validation.constraints.NotNull;

public record HeartRateBar(
        @NotNull Integer min,
        @NotNull Integer max
) {

    public HeartRateBar {
        if ((min != null && min <= 0) || (max != null && max <= 0)) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
