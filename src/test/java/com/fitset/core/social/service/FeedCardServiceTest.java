package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.social.cache.RedisFeedCardCache;
import com.fitset.core.social.domain.FeedCard;
import com.fitset.core.social.domain.FeedCards;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 카드 조회")
class FeedCardServiceTest {
    @Mock
    RedisFeedCardCache cache;

    @Mock
    FeedCardQueryService query;

    @InjectMocks
    FeedCardService cards;

    private FeedCard card() {
        Workout workout = FeedFixture.benchWorkout(UUID.randomUUID());
        return FeedCard.of(FeedFixture.benchFeed(workout), workout, new ExerciseMuscles(List.of()), List.of());
    }

    @Test
    @DisplayName("누락된 카드만 조립해 저장하고 요청 순서를 지킨다")
    void loadsOnlyMissingCardsInOrder() {
        FeedCard cached = card();
        FeedCard missing = card();
        var ids = List.of(missing.feedId(), cached.feedId());
        given(cache.findAllByFeedIdIn(ids)).willReturn(List.of(cached));
        given(query.buildFeedCards(List.of(missing.feedId()))).willReturn(new FeedCards(List.of(missing)));

        assertThat(cards.getCards(ids).values()).containsExactly(missing, cached);
        verify(cache).saveAllIfAbsent(List.of(missing));
    }

    @Test
    @DisplayName("캐시에 모두 있으면 다시 조립하지 않는다")
    void usesCachedCards() {
        FeedCard cached = card();
        var ids = List.of(cached.feedId());
        given(cache.findAllByFeedIdIn(ids)).willReturn(List.of(cached));
        assertThat(cards.getCards(ids).values()).containsExactly(cached);
        verify(query, never()).buildFeedCards(any());
    }

    @Test
    @DisplayName("조회 도중 삭제된 카드는 빈 결과를 돌려준다")
    void missingCard() {
        UUID id = UUID.randomUUID();
        given(cache.findAllByFeedIdIn(List.of(id))).willReturn(List.of());
        given(query.buildFeedCards(List.of(id))).willReturn(new FeedCards(List.of()));

        assertThat(cards.findCard(id)).isEmpty();
    }
}
