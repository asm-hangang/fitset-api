package com.fitset.fixture.workout;

import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    /** 맨몸 종목은 weight 를 비워 둔다. 중량 볼륨이 쌓이지 않는 기록이 필요한 자리가 쓴다. */
    public static void persistBodyweightWorkoutAt(
            EntityManager em,
            UUID userId,
            Exercise exercise,
            Instant startedAt,
            Instant endedAt
    ) {
        WorkoutEntity entity = new WorkoutEntity(
                userId, null, startedAt, endedAt, WorkoutFixture.ACTIVE_DURATION_SECONDS);
        em.persist(entity);
        WorkoutExerciseEntity exerciseEntity = new WorkoutExerciseEntity(entity.getId(), exercise.id(), 0);
        em.persist(exerciseEntity);
        em.persist(new WorkoutExerciseSetEntity(
                exerciseEntity.getId(), userId, exercise.id(), 0, null, 10, null, 60));

        em.flush();
        em.clear();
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
        NewWorkout newWorkout =
                WorkoutFixture.benchNewWorkout(userId, workoutTemplateId, exercise, startedAt, endedAt);

        WorkoutEntity entity = new WorkoutEntity(newWorkout.userId(), newWorkout.workoutTemplateId(),
                newWorkout.startedAt(), newWorkout.endedAt(), newWorkout.activeDuration());
        em.persist(entity);
        List<WorkoutExercise> exercises = new ArrayList<>();
        for (NewWorkoutExercise newExercise : newWorkout.exercises()) {
            WorkoutExerciseEntity exerciseEntity =
                    new WorkoutExerciseEntity(entity.getId(), newExercise.exerciseId(), exercises.size());
            em.persist(exerciseEntity);
            List<WorkoutExerciseSet> sets = new ArrayList<>();
            for (NewWorkoutSet newSet : newExercise.sets()) {
                WorkoutExerciseSetEntity setEntity = new WorkoutExerciseSetEntity(
                        exerciseEntity.getId(), userId, newExercise.exerciseId(),
                        sets.size(), newSet.weight(), newSet.reps(), newSet.duration(), newSet.rest());
                em.persist(setEntity);
                sets.add(new WorkoutExerciseSet(setEntity.getId(), setEntity.getWeight(),
                        setEntity.getReps(), setEntity.getDuration(), setEntity.getRest()));
            }
            exercises.add(new WorkoutExercise(exerciseEntity.getId(), newExercise.exerciseId(), sets));
        }

        em.flush();
        em.clear();
        return new Workout(entity.getId(), userId, workoutTemplateId,
                startedAt, endedAt, WorkoutFixture.ACTIVE_DURATION_SECONDS, exercises);
    }
}
