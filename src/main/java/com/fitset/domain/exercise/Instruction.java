package com.fitset.domain.exercise;

import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;

public record Instruction(
        int stepOrder,
        String content
) {

    private static final int MAX_CONTENT_LENGTH = 500;

    public Instruction {
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }
}
