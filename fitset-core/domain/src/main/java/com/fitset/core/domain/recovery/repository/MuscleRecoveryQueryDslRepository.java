package com.fitset.core.domain.recovery.repository;

import static com.fitset.core.domain.workout.QWorkout.workout;
import static com.fitset.core.domain.workout.QWorkoutExercise.workoutExercise;
import static com.fitset.core.domain.workout.QWorkoutExerciseSet.workoutExerciseSet;
import com.fitset.core.domain.recovery.ExerciseLoad;
import com.fitset.core.domain.recovery.RecoveryWindow;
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
public class MuscleRecoveryQueryDslRepository {

    private static final NumberExpression<Long> SET_COUNT = workoutExerciseSet.count();

    private final JPAQueryFactory queryFactory;

    public List<ExerciseLoad> findExerciseLoadsOwnedBy(UUID userId, RecoveryWindow window) {
        return queryFactory
                .select(workoutExerciseSet.exerciseId, workout.endedAt, SET_COUNT)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(workout.userId.eq(userId), endedIn(window), workout.deletedAt.isNull())
                .groupBy(workout.id, workout.endedAt, workoutExerciseSet.exerciseId)
                .fetch().stream()
                .map(this::toExerciseLoad)
                .toList();
    }

    private ExerciseLoad toExerciseLoad(Tuple row) {
        return new ExerciseLoad(
                row.get(workoutExerciseSet.exerciseId),
                row.get(workout.endedAt),
                row.get(SET_COUNT).intValue());
    }

    private BooleanExpression endedIn(RecoveryWindow window) {
        return workout.endedAt.goe(window.from()).and(workout.endedAt.loe(window.to()));
    }
}
