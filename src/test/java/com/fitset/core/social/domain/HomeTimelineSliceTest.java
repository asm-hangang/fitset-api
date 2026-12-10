package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("홈 타임라인 조각")
class HomeTimelineSliceTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID followee = UUID.randomUUID();
    private final UUID unfollowed = UUID.randomUUID();
    private final HomeTimelineSlice timeline = new HomeTimelineSlice(List.of(), Set.of(owner, followee), false);

    private static FeedCard cardOf(UUID authorId, FeedVisibility visibility) {
        Workout workout = FeedFixture.benchWorkout(authorId);
        return FeedCard.of(
                FeedFixture.benchFeed(authorId, visibility, false), workout, new ExerciseMuscles(List.of()), List.of());
    }

    @Nested
    @DisplayName("타임라인 밖 작성자의 카드가 섞였는지 판단할 때")
    class HasStaleAuthorIn {

        @Test
        @DisplayName("나와 팔로잉의 카드뿐이면 섞이지 않았다")
        void falseWhenAllAuthorsOnTimeline() {
            List<FeedCard> cards =
                    List.of(cardOf(owner, FeedVisibility.PUBLIC), cardOf(followee, FeedVisibility.PUBLIC));

            assertThat(timeline.hasStaleAuthorIn(cards)).isFalse();
        }

        @Test
        @DisplayName("팔로우를 끊은 작성자의 카드가 있으면 섞였다")
        void trueWhenUnfollowedAuthorIncluded() {
            List<FeedCard> cards =
                    List.of(cardOf(followee, FeedVisibility.PUBLIC), cardOf(unfollowed, FeedVisibility.PUBLIC));

            assertThat(timeline.hasStaleAuthorIn(cards)).isTrue();
        }
    }

    @Nested
    @DisplayName("타임라인에 보일 카드를 고를 때")
    class CardsVisibleTo {

        @Test
        @DisplayName("팔로우를 끊은 작성자의 카드와 팔로잉의 비공개 카드를 빼고 순서를 지킨다")
        void excludesUnfollowedAndPrivateKeepingOrder() {
            FeedCard followeePublic = cardOf(followee, FeedVisibility.PUBLIC);
            FeedCard ownPrivate = cardOf(owner, FeedVisibility.PRIVATE);
            List<FeedCard> cards = List.of(
                    followeePublic,
                    cardOf(unfollowed, FeedVisibility.PUBLIC),
                    cardOf(followee, FeedVisibility.PRIVATE),
                    ownPrivate);

            assertThat(timeline.cardsVisibleTo(owner, cards)).containsExactly(followeePublic, ownPrivate);
        }
    }
}
