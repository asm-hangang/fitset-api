package com.fitset.core.social.domain;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.user.domain.UserProfile;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public record FeedAuthors(List<FeedAuthor> values) {

    public FeedAuthors {
        values = List.copyOf(values);
    }

    public static FeedAuthors from(List<UserProfile> profiles) {
        return new FeedAuthors(profiles.stream().map(FeedAuthor::from).toList());
    }

    public Optional<FeedAuthor> findById(UUID userId) {
        return values.stream().filter(item -> item.userId().equals(userId)).findFirst();
    }

    public List<UUID> missingIdsAmong(List<UUID> userIds) {
        Set<UUID> heldUserIds = values.stream().map(FeedAuthor::userId).collect(toUnmodifiableSet());

        return userIds.stream().filter(userId -> !heldUserIds.contains(userId)).toList();
    }

    public FeedAuthors mergedWith(FeedAuthors others) {
        return new FeedAuthors(
                Stream.concat(values.stream(), others.values.stream()).toList());
    }
}
