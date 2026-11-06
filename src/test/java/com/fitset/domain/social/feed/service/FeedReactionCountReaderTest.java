package com.fitset.domain.social.feed.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedReactionCounts;
import com.fitset.domain.social.feed.repository.FeedReactionDeltaRedisRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 반응 수 읽기")
class FeedReactionCountReaderTest {

    @Mock FeedRepository feedRepository;
    @Mock FeedReactionDeltaRedisRepository feedReactionDeltaRedisRepository;
    @InjectMocks FeedReactionCountReader feedReactionCountReader;

    private final UUID feed = UUID.randomUUID();

    @Test
    @DisplayName("반응 수는 컬럼 값에 Redis 에 쌓인 증감을 더한 값이다")
    void countsArePersistedPlusPending() {
        given(feedRepository.findReactionCountsByIdIn(List.of(feed))).willReturn(List.of(new FeedReactionCount(feed, 7, 1)));
        given(feedReactionDeltaRedisRepository.findAllByFeedIdIn(List.of(feed))).willReturn(List.of(new FeedReactionCount(feed, 2, 0)));

        FeedReactionCounts counts = feedReactionCountReader.read(List.of(feed));

        assertThat(counts.likeCountOf(feed)).isEqualTo(9);
        assertThat(counts.commentCountOf(feed)).isEqualTo(1);
    }
}
