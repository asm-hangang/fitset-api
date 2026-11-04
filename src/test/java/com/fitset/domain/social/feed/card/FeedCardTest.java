package com.fitset.domain.social.feed.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.social.feed.Feed;
import com.fitset.domain.social.feed.FeedVisibility;
import com.fitset.domain.workout.Workout;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 카드")
class FeedCardTest {

    private static FeedCard cardOf(Feed feed) {
        Workout workout = FeedFixture.benchWorkout(feed.getUserId());
        return FeedCard.of(feed, workout, new ExerciseMuscles(List.of()), List.of());
    }

    @Nested
    @DisplayName("타임라인에 보일지 판단할 때")
    class IsOnTimelineOf {

        private final UUID owner = UUID.randomUUID();
        private final UUID followee = UUID.randomUUID();

        @Test
        @DisplayName("팔로잉의 공개 피드는 보인다")
        void showsFolloweePublicFeed() {
            FeedCard card = cardOf(FeedFixture.benchFeed(followee, FeedVisibility.PUBLIC, false));

            assertThat(card.isOnTimelineOf(owner, Set.of(owner, followee))).isTrue();
        }

        @Test
        @DisplayName("팔로잉의 비공개 피드는 보이지 않는다")
        void hidesFolloweePrivateFeed() {
            FeedCard card = cardOf(FeedFixture.benchFeed(followee, FeedVisibility.PRIVATE, false));

            assertThat(card.isOnTimelineOf(owner, Set.of(owner, followee))).isFalse();
        }

        @Test
        @DisplayName("내 비공개 피드는 보인다")
        void showsOwnPrivateFeed() {
            FeedCard card = cardOf(FeedFixture.benchFeed(owner, FeedVisibility.PRIVATE, false));

            assertThat(card.isOnTimelineOf(owner, Set.of(owner))).isTrue();
        }

        @Test
        @DisplayName("팔로우를 끊은 사용자의 피드는 공개여도 보이지 않는다")
        void hidesUnfollowedAuthorFeed() {
            FeedCard card = cardOf(FeedFixture.benchFeed(followee, FeedVisibility.PUBLIC, false));

            assertThat(card.isOnTimelineOf(owner, Set.of(owner))).isFalse();
        }
    }

    @Nested
    @DisplayName("무게를 숨길지 판단할 때")
    class IsWeightHiddenFrom {

        @Test
        @DisplayName("무게 숨김 피드는 작성자가 아닌 사람에게만 숨긴다")
        void hidesWeightOnlyFromOthers() {
            UUID author = UUID.randomUUID();
            FeedCard card = cardOf(FeedFixture.benchFeed(author, FeedVisibility.PUBLIC, true));

            assertThat(card.isWeightHiddenFrom(UUID.randomUUID())).isTrue();
            assertThat(card.isWeightHiddenFrom(author)).isFalse();
        }
    }
}
