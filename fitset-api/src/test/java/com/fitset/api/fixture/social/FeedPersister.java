package com.fitset.api.fixture.social;

import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.workout.CreateWorkoutUseCase;
import com.fitset.api.workout.mapper.CreateWorkoutMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.fixture.exercise.ExercisePersister;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLike;
import com.fitset.core.domain.social.feed.FeedVisibility;
import com.fitset.core.domain.workout.Workout;
import jakarta.persistence.EntityManager;
import java.util.UUID;

public final class FeedPersister {

    private FeedPersister() {}

    /** 벤치프레스 종목·기록을 새로 심고 그 기록과 함께 만든 피드를 돌려준다. 한 테스트에서 피드를 여럿 심으면 종목을 받는 쪽을 쓴다. */
    public static UUID persistBenchFeed(EntityManager em, UUID userId) {
        return persistBenchFeed(em, userId, ExercisePersister.persistBenchPress(em));
    }

    /** 프로덕션과 같은 길(요청 DTO → 엔티티)로 만든다. */
    public static UUID persistBenchFeed(EntityManager em, UUID userId, Exercise bench) {
        return persistBenchFeed(em, userId, bench, FeedVisibility.PUBLIC, false);
    }

    public static UUID persistBenchFeed(
            EntityManager em,
            UUID userId,
            Exercise bench,
            FeedVisibility visibility,
            boolean hideWeight
    ) {
        CreateWorkoutUseCase.Input input = WorkoutFixture.benchWorkoutRequest(bench.getId(), visibility, hideWeight)
                .toInput(userId);
        Workout workout = CreateWorkoutMapper.toWorkout(input);
        em.persist(workout);
        Feed feed = CreateWorkoutMapper.toFeed(input, workout);
        em.persist(feed);
        em.flush();
        em.clear();

        return feed.getId();
    }

    public static UUID persistComment(EntityManager em, UUID feedId, UUID userId) {
        FeedComment comment = new FeedComment(feedId, userId, FeedFixture.commentRequest().content());
        em.persist(comment);
        em.flush();
        em.clear();

        return comment.getId();
    }

    public static void persistLike(EntityManager em, UUID feedId, UUID userId) {
        em.persist(new FeedLike(feedId, userId));
        em.flush();
        em.clear();
    }

    public static void persistCommentLike(EntityManager em, UUID commentId, UUID userId) {
        em.persist(new FeedCommentLike(em.find(FeedComment.class, commentId), userId));
        em.flush();
        em.clear();
    }
}
