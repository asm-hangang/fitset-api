package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.FeedReactionCount;
import com.fitset.core.social.domain.FeedReactionCounts;
import com.fitset.core.social.repository.FeedReactionCountRedisRepository;
import com.fitset.core.social.repository.FeedRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 반응 수 리더")
class FeedReactionCountReaderTest {

    @Mock
    FeedReactionCountRedisRepository feedReactionCountRedisRepository;

    @Mock
    FeedRepository feedRepository;

    @InjectMocks
    FeedReactionCountReader feedReactionCountReader;

    @Nested
    @DisplayName("반응 수를 읽을 때")
    class ReadAll {

        private final UUID cachedFeedId = UUID.randomUUID();
        private final UUID missingFeedId = UUID.randomUUID();
        private final FeedReactionCount cachedCount = new FeedReactionCount(cachedFeedId, 3, 2);

        @Test
        @DisplayName("모두 캐시에 있으면 DB 를 읽지 않는다")
        void returnsCachedCountsWithoutDatabase() {
            given(feedReactionCountRedisRepository.findAllByFeedIdIn(List.of(cachedFeedId)))
                    .willReturn(List.of(cachedCount));

            FeedReactionCounts counts = feedReactionCountReader.readAll(List.of(cachedFeedId));

            assertThat(counts.likeCountOf(cachedFeedId)).isEqualTo(3);
            assertThat(counts.commentCountOf(cachedFeedId)).isEqualTo(2);
            verify(feedRepository, never()).findReactionCountsByIdIn(any());
        }

        @Test
        @DisplayName("캐시에 없는 피드만 DB 에서 읽어 캐시에 채운다")
        void loadsOnlyMissingCountsAndCachesThem() {
            // given
            List<UUID> feedIds = List.of(cachedFeedId, missingFeedId);
            FeedReactionCount persistedCount = new FeedReactionCount(missingFeedId, 5, 1);
            given(feedReactionCountRedisRepository.findAllByFeedIdIn(feedIds)).willReturn(List.of(cachedCount));
            given(feedRepository.findReactionCountsByIdIn(List.of(missingFeedId)))
                    .willReturn(List.of(persistedCount));

            // when
            FeedReactionCounts counts = feedReactionCountReader.readAll(feedIds);

            // then
            assertThat(counts.likeCountOf(cachedFeedId)).isEqualTo(3);
            assertThat(counts.likeCountOf(missingFeedId)).isEqualTo(5);
            assertThat(counts.commentCountOf(missingFeedId)).isEqualTo(1);
            verify(feedReactionCountRedisRepository).saveAllIfAbsent(List.of(persistedCount));
        }
    }
}
