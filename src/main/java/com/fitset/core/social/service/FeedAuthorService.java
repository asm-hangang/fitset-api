package com.fitset.core.social.service;

import com.fitset.core.social.cache.RedisFeedAuthorCache;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.domain.FeedAuthors;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedAuthorService {

    private final RedisFeedAuthorCache redisFeedAuthorCache;

    private final ProfileService profileService;

    public Optional<FeedAuthor> findAuthor(UUID userId) {
        return getAuthors(List.of(userId)).findById(userId);
    }

    public FeedAuthors getAuthors(List<UUID> userIds) {
        FeedAuthors cachedAuthors = new FeedAuthors(redisFeedAuthorCache.findAllByUserIdIn(userIds));
        List<UUID> missingUserIds = cachedAuthors.missingIdsAmong(userIds);
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        FeedAuthors loadedAuthors = FeedAuthors.from(profileService.getProfilesByUserIds(missingUserIds));
        redisFeedAuthorCache.saveAllIfAbsent(loadedAuthors.values());

        return cachedAuthors.mergedWith(loadedAuthors);
    }

    public void invalidate(UUID userId) {
        redisFeedAuthorCache.invalidate(userId);
    }
}
