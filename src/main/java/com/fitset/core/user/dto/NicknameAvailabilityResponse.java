package com.fitset.core.user.dto;

public record NicknameAvailabilityResponse(
        boolean available
) {

    public static NicknameAvailabilityResponse of(boolean available) {
        return new NicknameAvailabilityResponse(available);
    }
}
