package com.fitset.fixture.social;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedCommentLike;
import com.fitset.social.domain.FeedLike;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.CreateFeedRequest;
import com.fitset.fixture.exercise.ExercisePersister;
import com.fitset.fixture.workout.WorkoutPersister;
import com.fitset.workout.domain.Workout;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;

public final class FeedPersister {

    private FeedPersister() {}

    /** 벤치프레스 종목·기록을 새로 심고 그 기록을 공유한 피드를 돌려준다. 한 테스트에서 피드를 여럿 심으면 종목을 받는 쪽을 쓴다. */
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
        Workout workout = em.find(Workout.class, WorkoutPersister.persistBenchWorkout(em, userId, bench));
        List<ExerciseMuscle> exerciseMuscles = em.createQuery(
                        "select m from ExerciseMuscle m where m.exerciseId = :exerciseId", ExerciseMuscle.class)
                .setParameter("exerciseId", bench.getId())
                .getResultList();
        List<Muscle> muscles = exerciseMuscles.stream()
                .map(exerciseMuscle -> em.find(Muscle.class, exerciseMuscle.getMuscleId()))
                .toList();
        Feed feed = new CreateFeedRequest(workout.getId(), null, visibility, hideWeight).toFeed(workout, exerciseMuscles, muscles);
        em.persist(feed);
        em.flush();
        em.clear();

        return feed.getId();
    }

    public static UUID persistComment(EntityManager em, UUID feedId, UUID userId) {
        FeedComment comment = FeedFixture.commentRequest().toComment(feedId, userId);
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
