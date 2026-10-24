package com.fitset.fixture.social;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.controller.CreateCommentRequest;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.usecase.CreateWorkoutUseCase;
import java.util.UUID;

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
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), visibility, hideWeight)
                .toInput(userId);

        return input.toFeed(input.toWorkout());
    }

    public static Feed benchFeedWithHeartRate(UUID userId, boolean hideHeartRate) {
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequestWithHeartRate(UUID.randomUUID(), hideHeartRate)
                .toInput(userId);

        return input.toFeed(input.toWorkout());
    }
}
