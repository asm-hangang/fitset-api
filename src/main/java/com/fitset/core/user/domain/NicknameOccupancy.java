package com.fitset.core.user.domain;

import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record NicknameOccupancy(@Nullable UUID holderId) {
    public boolean isAvailableTo(UUID userId) {
        return holderId == null || holderId.equals(userId);
    }

    public void verifyAvailableTo(UUID userId) {
        if (!isAvailableTo(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.NICKNAME_DUPLICATED);
        }
    }
}
