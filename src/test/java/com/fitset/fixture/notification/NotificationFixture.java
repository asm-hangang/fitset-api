package com.fitset.fixture.notification;

import com.fitset.domain.notification.Notification;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class NotificationFixture {

    private NotificationFixture() {}

    public static Notification withId(Notification notification) {
        ReflectionTestUtils.setField(notification, "id", UUID.randomUUID());
        return notification;
    }
}
