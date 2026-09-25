package com.fitset.stats.dao;

import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workout.domain.QWorkoutExercise.workoutExercise;
import static com.fitset.workout.domain.QWorkoutExerciseSet.workoutExerciseSet;

import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.workout.domain.Workout;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutStatsDao {

    private static final NumberExpression<Long> WORKOUT_COUNT = workout.count();
    private static final NumberExpression<Long> WORKOUT_DAYS = Expressions
            .dateTemplate(LocalDate.class, "cast({0} + 9 hour as LocalDate)", workout.startedAt)
            .countDistinct();
    private static final NumberExpression<Long> TOTAL_ACTIVE_DURATION = workout.activeDuration.sumLong();
    private static final NumberExpression<Long> SET_COUNT = workoutExerciseSet.count();
    private static final NumberExpression<Long> TOTAL_REPS = workoutExerciseSet.reps.sumLong();
    private static final NumberExpression<BigDecimal> VOLUME =
            workoutExerciseSet.weight.multiply(workoutExerciseSet.reps).sumBigDecimal();

    private final JPAQueryFactory queryFactory;

    public WorkoutTotal findTotalOwnedBy(UUID userId, StatsPeriod period) {
        Tuple row = queryFactory
                .select(WORKOUT_COUNT, WORKOUT_DAYS, TOTAL_ACTIVE_DURATION)
                .from(workout)
                .where(workout.userId.eq(userId), startedIn(period), workout.deletedAt.isNull())
                .fetchOne();

        return new WorkoutTotal(
                intOf(row.get(WORKOUT_COUNT)),
                intOf(row.get(WORKOUT_DAYS)),
                intOf(row.get(TOTAL_ACTIVE_DURATION)));
    }

    public List<Workout> findWorkoutsOwnedBy(UUID userId, StatsPeriod period) {
        return queryFactory
                .selectFrom(workout)
                .where(workout.userId.eq(userId), startedIn(period), workout.deletedAt.isNull())
                .fetch();
    }

    public List<ExerciseVolume> findExerciseVolumesOwnedBy(UUID userId, StatsPeriod period) {
        return queryFactory
                .select(workoutExerciseSet.exerciseId, SET_COUNT, TOTAL_REPS, VOLUME)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(workout.userId.eq(userId), startedIn(period), workout.deletedAt.isNull())
                .groupBy(workoutExerciseSet.exerciseId)
                .fetch().stream()
                .map(this::toExerciseVolume)
                .toList();
    }

    private ExerciseVolume toExerciseVolume(Tuple row) {
        return new ExerciseVolume(
                row.get(workoutExerciseSet.exerciseId),
                intOf(row.get(SET_COUNT)),
                intOf(row.get(TOTAL_REPS)),
                volumeOf(row.get(VOLUME)));
    }

    private BooleanExpression startedIn(StatsPeriod period) {
        return workout.startedAt.goe(period.startInclusive())
                .and(workout.startedAt.lt(period.endExclusive()));
    }

    private int intOf(Number value) {
        return value == null ? 0 : value.intValue();
    }

    private BigDecimal volumeOf(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
