package com.fitset.domain.social.feed.service;

import static org.mockito.Mockito.verify;

import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.repository.FeedAuthorRedisRepository;
import com.fitset.domain.social.feed.repository.FeedCardRedisRepository;
import com.fitset.domain.user.profile.UserProfileChangedEvent;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 캐시 이벤트 서비스")
class FeedCacheEventServiceTest {

    @Mock FeedCardRedisRepository feedCardRedisRepository;
    @Mock FeedAuthorRedisRepository feedAuthorRedisRepository;
    @InjectMocks FeedCacheEventService feedCacheEventService;

    @Test
    @DisplayName("기록이 바뀌거나 피드가 지워지면 그 피드 카드를 무효화한다")
    void invalidatesChangedCards() {
        List<UUID> feedIds = List.of(UUID.randomUUID(), UUID.randomUUID());

        feedCacheEventService.invalidateCards(new FeedChangedEvent(feedIds));

        verify(feedCardRedisRepository).invalidateAll(feedIds);
    }

    @Test
    @DisplayName("프로필이 바뀌면 그 작성자 캐시를 무효화한다")
    void invalidatesChangedAuthor() {
        UUID userId = UUID.randomUUID();

        feedCacheEventService.invalidateAuthor(new UserProfileChangedEvent(userId));

        verify(feedAuthorRedisRepository).invalidate(userId);
    }
}
