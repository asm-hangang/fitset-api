package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.training.domain.Workout;
import com.fitset.fixture.social.FeedFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("피드 목록")
class FeedsTest {

    private final UUID author = UUID.randomUUID();
    private final Workout firstWorkout = FeedFixture.benchWorkout(author);
    private final Workout secondWorkout = FeedFixture.benchWorkout(author);
    private final Feed first = FeedFixture.benchFeed(firstWorkout);
    private final Feed second = FeedFixture.benchFeed(secondWorkout);
    private final Feeds feeds = new Feeds(List.of(first, second));

    @Test
    @DisplayName("피드와 운동 기록의 id 를 목록 순서대로 돌려준다")
    void returnsIdsAndWorkoutIdsInOrder() {
        assertThat(feeds.ids()).containsExactly(first.getId(), second.getId());
        assertThat(feeds.workoutIds()).containsExactly(firstWorkout.getId(), secondWorkout.getId());
    }

    @Test
    @DisplayName("같은 작성자는 한 번만 돌려준다")
    void distinctAuthors() {
        assertThat(feeds.authorIds()).containsExactly(author);
    }
}
