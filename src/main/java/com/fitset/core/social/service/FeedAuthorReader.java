package com.fitset.core.social.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.repository.FeedAuthorRedisRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedAuthorReader {

    private final FeedAuthorRedisRepository feedAuthorRedisRepository;
    private final UserProfileRepository userProfileRepository;

    public List<FeedAuthor> readAll(List<UUID> userIds) {
        List<FeedAuthor> cachedAuthors = feedAuthorRedisRepository.findAllByUserIdIn(userIds);
        Set<UUID> cachedUserIds = cachedAuthors.stream().map(FeedAuthor::userId).collect(toUnmodifiableSet());
        List<UUID> missingUserIds = userIds.stream()
                .filter(userId -> !cachedUserIds.contains(userId))
                .toList();
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        List<FeedAuthor> loadedAuthors = userProfileRepository.findAllByUserIdIn(missingUserIds).stream()
                .map(FeedAuthor::from)
                .toList();
        feedAuthorRedisRepository.saveAllIfAbsent(loadedAuthors);

        return Stream.concat(cachedAuthors.stream(), loadedAuthors.stream()).toList();
    }

    public void invalidate(UUID userId) {
        feedAuthorRedisRepository.invalidate(userId);
    }
}
