package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedAuthors;
import com.fitset.core.social.repository.FeedAuthorRedisRepository;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedAuthorService {

    private final FeedAuthorRedisRepository feedAuthorRedisRepository;

    private final ProfileService profileService;

    public FeedAuthors getAuthors(List<UUID> userIds) {
        FeedAuthors cachedAuthors = new FeedAuthors(feedAuthorRedisRepository.findAllByUserIdIn(userIds));
        List<UUID> missingUserIds = cachedAuthors.missingIdsAmong(userIds);
        if (missingUserIds.isEmpty()) {
            return cachedAuthors;
        }
        FeedAuthors loadedAuthors = FeedAuthors.from(profileService.getProfilesByUserIds(missingUserIds));
        feedAuthorRedisRepository.saveAllIfAbsent(loadedAuthors.values());

        return cachedAuthors.mergedWith(loadedAuthors);
    }

    public void invalidate(UUID userId) {
        feedAuthorRedisRepository.invalidate(userId);
    }
}
