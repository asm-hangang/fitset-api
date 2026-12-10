package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 카드 목록")
class FeedCardsTest {

    private final UUID author = UUID.randomUUID();
    private final Workout firstWorkout = FeedFixture.benchWorkout(author);
    private final Workout secondWorkout = FeedFixture.benchWorkout(author);
    private final Feed firstFeed = FeedFixture.benchFeed(firstWorkout);
    private final Feed secondFeed = FeedFixture.benchFeed(secondWorkout);

    private FeedCards cardsOf(List<Feed> feeds) {
        return FeedCards.of(feeds, List.of(firstWorkout, secondWorkout), new ExerciseMuscles(List.of()), List.of());
    }

    @Nested
    @DisplayName("피드와 운동으로 카드를 만들 때")
    class Of {

        @Test
        @DisplayName("피드마다 제 운동을 맞물려 피드 순서대로 만든다")
        void pairsEachFeedWithItsWorkout() {
            FeedCards cards = cardsOf(List.of(secondFeed, firstFeed));

            assertThat(cards.values())
                    .extracting(FeedCard::feedId)
                    .containsExactly(secondFeed.getId(), firstFeed.getId());
            assertThat(cards.values())
                    .extracting(card -> card.workout().workoutId())
                    .containsExactly(secondWorkout.getId(), firstWorkout.getId());
        }
    }

    @Nested
    @DisplayName("쥐고 있지 않은 피드를 고를 때")
    class MissingIdsAmong {

        @Test
        @DisplayName("카드가 없는 피드만 요청 순서대로 돌려준다")
        void returnsIdsWithoutCardInOrder() {
            UUID missing = UUID.randomUUID();
            UUID alsoMissing = UUID.randomUUID();
            FeedCards cards = cardsOf(List.of(firstFeed));

            assertThat(cards.missingIdsAmong(List.of(missing, firstFeed.getId(), alsoMissing)))
                    .containsExactly(missing, alsoMissing);
        }

        @Test
        @DisplayName("모두 쥐고 있으면 비어 있다")
        void emptyWhenAllHeld() {
            FeedCards cards = cardsOf(List.of(firstFeed, secondFeed));

            assertThat(cards.missingIdsAmong(List.of(firstFeed.getId(), secondFeed.getId())))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("다른 카드 목록과 합칠 때")
    class MergedInOrderOf {

        @Test
        @DisplayName("요청한 피드 순서대로 늘어놓고 카드가 없는 피드는 뺀다")
        void ordersByRequestedIdsSkippingMissing() {
            FeedCards cached = cardsOf(List.of(secondFeed));
            FeedCards built = cardsOf(List.of(firstFeed));

            FeedCards merged =
                    cached.mergedInOrderOf(List.of(firstFeed.getId(), UUID.randomUUID(), secondFeed.getId()), built);

            assertThat(merged.feedIds()).containsExactly(firstFeed.getId(), secondFeed.getId());
        }
    }

    @Nested
    @DisplayName("작성자를 답할 때")
    class AuthorIds {

        @Test
        @DisplayName("같은 작성자는 한 번만 돌려준다")
        void distinctAuthors() {
            FeedCards cards = cardsOf(List.of(firstFeed, secondFeed));

            assertThat(cards.authorIds()).containsExactly(author);
        }
    }
}
