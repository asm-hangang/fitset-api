package com.fitset.core.social.domain;

import java.util.List;
import java.util.UUID;

public record Feeds(List<Feed> values) {

    public Feeds {
        values = List.copyOf(values);
    }

    public List<UUID> ids() {
        return values.stream().map(Feed::getId).toList();
    }

    public List<UUID> workoutIds() {
        return values.stream().map(Feed::getWorkoutId).toList();
    }

    public List<UUID> authorIds() {
        return values.stream().map(Feed::getUserId).distinct().toList();
    }
}
