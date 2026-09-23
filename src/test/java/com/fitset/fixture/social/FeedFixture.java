package com.fitset.fixture.social;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.CreateCommentRequest;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.fixture.exercise.MuscleFixture;
import com.fitset.fixture.workout.WorkoutFixture;
import com.fitset.workout.domain.Workout;
import java.util.List;
import java.util.UUID;

public final class FeedFixture {

    public static final String COMMENT_CONTENT = "축하해요!";
    public static final String BENCH_FEED_TITLE = "금요일 저녁 가슴 운동";

    private FeedFixture() {}

    public static CreateCommentRequest commentRequest() {
        return new CreateCommentRequest(COMMENT_CONTENT);
    }

    /** 벤치프레스(가슴 주동·삼두 보조) 한 종목을 금요일 저녁(KST)에 한 기록으로 만든 피드. */
    public static Feed benchFeed(UUID userId) {
        return benchFeed(userId, FeedVisibility.PUBLIC, false);
    }

    public static Feed benchFeed(UUID userId, FeedVisibility visibility, Boolean hideWeight) {
        UUID exerciseId = UUID.randomUUID();
        UUID chestId = UUID.randomUUID();
        UUID tricepsId = UUID.randomUUID();
        Workout workout = WorkoutFixture.benchWorkoutRequest(null, exerciseId).toWorkout(userId);

        return new CreateFeedRequest(null, null, visibility, hideWeight).toFeed(
                workout,
                List.of(new ExerciseMuscle(exerciseId, chestId, MuscleRole.PRIMARY),
                        new ExerciseMuscle(exerciseId, tricepsId, MuscleRole.SECONDARY)),
                List.of(MuscleFixture.chestEntity(chestId), MuscleFixture.tricepsEntity(tricepsId)));
    }
}
