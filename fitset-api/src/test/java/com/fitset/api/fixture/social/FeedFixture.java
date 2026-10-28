package com.fitset.api.fixture.social;

import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.social.comment.controller.dto.CreateCommentRequest;
import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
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
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), visibility, hideWeight)
                .toInput(userId);

        return CreateWorkoutMapper.toFeed(input, CreateWorkoutMapper.toWorkout(input));
    }

    public static Feed benchFeedWithHeartRate(UUID userId, boolean hideHeartRate) {
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequestWithHeartRate(UUID.randomUUID(), hideHeartRate)
                .toInput(userId);

        return CreateWorkoutMapper.toFeed(input, CreateWorkoutMapper.toWorkout(input));
    }

    /** 저장된 것처럼 id 가 심긴 벤치프레스 기록. 피드 목록 조립 테스트에서 {@link #benchFeed(Workout)} 와 짝지어 쓴다. */
    public static Workout benchWorkout(UUID userId) {
        Workout workout = CreateWorkoutMapper.toWorkout(
                WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), FeedVisibility.PUBLIC, false).toInput(userId));
        ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());

        return workout;
    }

    /** 저장된 것처럼 id 가 심긴, 주어진 기록의 공개 피드. */
    public static Feed benchFeed(Workout workout) {
        Feed feed = CreateWorkoutMapper.toFeed(
                WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), FeedVisibility.PUBLIC, false)
                        .toInput(workout.getUserId()),
                workout);
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

        return feed;
    }
}
