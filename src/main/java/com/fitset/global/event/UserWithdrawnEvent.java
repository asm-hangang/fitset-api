package com.fitset.global.event;

import java.util.UUID;

public record UserWithdrawnEvent(UUID userId) {

    public static final int NOTIFICATION_ORDER = 1;
    public static final int SOCIAL_ORDER = 2;
    public static final int TRAINING_ORDER = 3;
    public static final int USER_ORDER = 4;
}
