package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.entity.WorkoutEntity;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;

public final class WorkoutPersister {

    private WorkoutPersister() {}

    public static Workout persistBenchWorkout(EntityManager em, UUID userId, Exercise exercise) {
        return persistBenchWorkout(em, userId, null, exercise);
    }

    public static Workout persistBenchWorkout(
            EntityManager em,
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise
    ) {
        return persistBenchWorkoutAt(
                em, userId, workoutTemplateId, exercise, WorkoutFixture.STARTED_AT, WorkoutFixture.ENDED_AT);
    }

    // 도메인 애그리거트를 엔티티로 내려 심는다. 매니저가 하는 일을 픽스처가 그대로 따라 한다.
    public static Workout persistBenchWorkoutAt(
            EntityManager em,
            UUID userId,
            UUID workoutTemplateId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        Workout workout =
                WorkoutFixture.benchWorkout(userId, workoutTemplateId, exercise, startedAt, endedAt);

        WorkoutEntity entity = WorkoutEntity.of(workout);
        em.persist(entity);
        for (WorkoutExercise workoutExercise : workout.exercises()) {
            WorkoutExerciseEntity exerciseEntity =
                    WorkoutExerciseEntity.of(entity.getId(), workoutExercise, 0);
            em.persist(exerciseEntity);
            int orderIndex = 0;
            for (WorkoutExerciseSet set : workoutExercise.sets()) {
                em.persist(WorkoutExerciseSetEntity.of(exerciseEntity.getId(), set, orderIndex++));
            }
        }

        em.flush();
        em.clear();
        return entity.toWorkout(workout.exercises());
    }
}
