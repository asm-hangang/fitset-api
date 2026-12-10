package com.fitset.fixture.social;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedSharing;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.CreateCommentRequest;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.dto.CreateWorkoutRequest;
import com.fitset.fixture.training.WorkoutFixture;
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

        return Feed.of(WorkoutFixture.toWorkout(userId, request), BENCH_FEED_TITLE, request.toShare());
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
        Feed feed = Feed.of(
                workout,
                BENCH_FEED_TITLE,
                WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), FeedVisibility.PUBLIC, false)
                        .toShare());
        ReflectionTestUtils.setField(feed, "id", UUID.randomUUID());

        return feed;
    }

    /** 워치 심박 요약까지 붙은 기록과 함께 만든 공개 피드. */
    public static Feed benchFeedWithHeartRate(UUID userId, boolean hideHeartRate) {
        CreateWorkoutRequest request =
                WorkoutFixture.benchWorkoutRequestWithHeartRate(UUID.randomUUID(), hideHeartRate);

        return Feed.of(WorkoutFixture.toWorkout(userId, request), BENCH_FEED_TITLE, request.toShare());
    }

    /** 저장된 기록에 붙는 피드. 앱이 기록을 저장할 때처럼 심박은 숨긴다. */
    public static Feed feedOf(Workout workout, FeedVisibility visibility, boolean hideWeight) {
        return new Feed(workout, BENCH_FEED_TITLE, null, new FeedSharing(visibility, hideWeight, true));
    }
}
