package com.fitset.core.social.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.service.FeedAuthorService;
import com.fitset.core.social.service.FeedCardService;
import com.fitset.core.user.event.UserProfileChangedEvent;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FeedCacheEventListenerTest {
    @Test
    @DisplayName("피드와 프로필 변경 시 해당 캐시를 무효화한다")
    void invalidatesChangedEntries() {
        var cards = mock(FeedCardService.class);
        var authors = mock(FeedAuthorService.class);
        var listener = new FeedCacheEventListener(cards, authors);
        var feed = FeedChangedEvent.of(UUID.randomUUID());
        UUID userId = UUID.randomUUID();
        listener.invalidateCards(feed);
        listener.invalidateAuthor(new UserProfileChangedEvent(userId));
        verify(cards).invalidateAll(feed.feedIds());
        verify(authors).invalidate(userId);
    }
}
