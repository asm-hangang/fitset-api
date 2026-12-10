package com.fitset.core.notification.domain;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Notifications(List<Notification> values) {

    public Notifications {
        values = List.copyOf(values);
    }

    public List<UUID> feedIds() {
        return values.stream()
                .map(Notification::getFeedId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    public List<UUID> actorIds() {
        return values.stream().map(Notification::getActorId).distinct().toList();
    }

    public List<UUID> commentIds() {
        return values.stream()
                .map(Notification::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
