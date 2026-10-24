package com.fitset.notification.controller;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record UpdateNotificationRequest(
        @NotNull @AssertTrue Boolean read
) {
}
