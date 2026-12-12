package com.fitset.core.social.service;

import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.repository.FeedAuthorRedisRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FeedAuthorService {

    private final FeedAuthorRedisRepository feedAuthorRedisRepository;

    public List<FeedAuthor> findCached(List<UUID> userIds) {
        return feedAuthorRedisRepository.findAllByUserIdIn(userIds);
    }

    public void cacheIfAbsent(List<FeedAuthor> authors) {
        feedAuthorRedisRepository.saveAllIfAbsent(authors);
    }

    public void invalidate(UUID userId) {
        feedAuthorRedisRepository.invalidate(userId);
    }
}
