package com.fitset.core.domain.fixture.social;

import com.fitset.core.domain.fixture.workout.WorkoutFixture;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedSharing;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.workout.Workout;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class FeedFixture {

    public static final String COMMENT_CONTENT = "축하해요!";

    private FeedFixture() {}

    /** 벤치프레스 기록과 함께 만든 공개 피드. 앱이 기록을 저장할 때처럼 심박은 숨긴다. */
    public static Feed benchFeed(UUID userId) {
        return feedOf(benchWorkoutOf(userId));
    }

    public static Feed benchFeed(UUID userId, FeedVisibility visibility, boolean hideWeight) {
        return feedOf(benchWorkoutOf(userId), visibility, hideWeight);
    }

    public static Feed benchFeedWithHeartRate(UUID userId, boolean hideHeartRate) {
        return new Feed(benchWorkoutOf(userId), null, new FeedSharing(FeedVisibility.PUBLIC, false, hideHeartRate));
    }

    /** 저장된 것처럼 id 가 심긴 벤치프레스 기록. 피드 목록 조립 테스트에서 {@link #benchFeed(Workout)} 와 짝지어 쓴다. */
    public static Workout benchWorkout(UUID userId) {
        Workout workout = benchWorkoutOf(userId);
        ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
        return workout;
    }

    /** 저장된 것처럼 id 가 심긴, 주어진 기록의 공개 피드. */
    public static Feed benchFeed(Workout workout) {
        Feed feed = feedOf(workout);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());
        return feed;
    }

    static Workout benchWorkoutOf(UUID userId) {
        return WorkoutFixture.benchWorkout(userId, UUID.randomUUID(), WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);
    }

    static Feed feedOf(Workout workout) {
        return feedOf(workout, FeedVisibility.PUBLIC, false);
    }

    public static Feed feedOf(Workout workout, FeedVisibility visibility, boolean hideWeight) {
        return new Feed(workout, null, new FeedSharing(visibility, hideWeight, true));
    }
}
