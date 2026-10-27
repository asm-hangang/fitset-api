package com.fitset.core.domain.fixture.notification;

import com.fitset.core.domain.notification.Notification;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class NotificationFixture {

    private NotificationFixture() {}

    public static Notification withId(Notification notification) {
        ReflectionTestUtils.setField(notification, "id", UUID.randomUUID());
        return notification;
    }
}
