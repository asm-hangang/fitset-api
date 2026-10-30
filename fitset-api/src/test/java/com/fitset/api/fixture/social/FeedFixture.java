package com.fitset.api.fixture.social;

import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.social.comment.controller.dto.CreateCommentRequest;
import com.fitset.api.workout.dto.CreateWorkoutRequest;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.workout.Workout;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class FeedFixture {

    public static final String COMMENT_CONTENT = "축하해요!";
    public static final String BENCH_FEED_TITLE = "금요일 저녁 가슴 운동";

    private FeedFixture() {}

    public static CreateCommentRequest commentRequest() {
        return new CreateCommentRequest(COMMENT_CONTENT);
    }

    /** 벤치프레스 한 종목 기록을 저장하며 함께 만든 피드. */
    public static Feed benchFeed(UUID userId) {
        return benchFeed(userId, FeedVisibility.PUBLIC, false);
    }

    public static Feed benchFeed(UUID userId, FeedVisibility visibility, boolean hideWeight) {
        CreateWorkoutRequest request = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), visibility, hideWeight);

        return request.toFeed(WorkoutFixture.toWorkout(userId, request));
    }

    /** 저장된 것처럼 id 가 심긴 벤치프레스 기록. 피드 목록 조립 테스트에서 {@link #benchFeed(Workout)} 와 짝지어 쓴다. */
    public static Workout benchWorkout(UUID userId) {
        Workout workout = WorkoutFixture.toWorkout(
                userId, WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), FeedVisibility.PUBLIC, false));
        ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());

        return workout;
    }

    /** 저장된 것처럼 id 가 심긴, 주어진 기록의 공개 피드. */
    public static Feed benchFeed(Workout workout) {
        Feed feed = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), FeedVisibility.PUBLIC, false).toFeed(workout);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

        return feed;
    }
}
