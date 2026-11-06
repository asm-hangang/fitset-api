package com.fitset.global.event;

import java.util.UUID;

public record UserLoggedOutEvent(UUID userId) {
}
