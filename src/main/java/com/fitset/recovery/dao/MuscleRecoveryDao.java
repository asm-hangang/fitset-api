package com.fitset.recovery.dao;

import com.fitset.recovery.domain.ExerciseLoad;
import com.fitset.recovery.domain.RecoveryWindow;
import com.fitset.workout.domain.QWorkout;
import com.fitset.workout.domain.QWorkoutExercise;
import com.fitset.workout.domain.QWorkoutExerciseSet;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MuscleRecoveryDao {

    private static final QWorkout WORKOUT = QWorkout.workout;
    private static final QWorkoutExercise WORKOUT_EXERCISE = QWorkoutExercise.workoutExercise;
    private static final QWorkoutExerciseSet EXERCISE_SET = QWorkoutExerciseSet.workoutExerciseSet;

    private static final NumberExpression<Long> SET_COUNT = EXERCISE_SET.count();

    private final JPAQueryFactory queryFactory;

    public List<ExerciseLoad> findExerciseLoadsOwnedBy(UUID userId, RecoveryWindow window) {
        return queryFactory
                .select(EXERCISE_SET.exerciseId, WORKOUT.endedAt, SET_COUNT)
                .from(EXERCISE_SET)
                .join(WORKOUT_EXERCISE).on(WORKOUT_EXERCISE.id.eq(EXERCISE_SET.workoutExercise.id))
                .join(WORKOUT).on(WORKOUT.id.eq(WORKOUT_EXERCISE.workout.id))
                .where(WORKOUT.userId.eq(userId), endedIn(window))
                .groupBy(WORKOUT.id, WORKOUT.endedAt, EXERCISE_SET.exerciseId)
                .fetch().stream()
                .map(this::toExerciseLoad)
                .toList();
    }

    private ExerciseLoad toExerciseLoad(Tuple row) {
        return new ExerciseLoad(
                row.get(EXERCISE_SET.exerciseId),
                row.get(WORKOUT.endedAt),
                row.get(SET_COUNT).intValue());
    }

    private BooleanExpression endedIn(RecoveryWindow window) {
        return WORKOUT.endedAt.goe(window.from()).and(WORKOUT.endedAt.loe(window.to()));
    }
}
