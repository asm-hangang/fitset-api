package com.fitset.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record UpdateNotificationRequest(
        @NotNull @AssertTrue Boolean read
) {
}
