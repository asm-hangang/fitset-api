package com.fitset.stats.repository;

import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.workout.entity.QWorkoutEntity;
import com.fitset.workout.entity.QWorkoutExerciseEntity;
import com.fitset.workout.entity.QWorkoutExerciseSetEntity;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutStatsRepository {

    private static final QWorkoutEntity WORKOUT = QWorkoutEntity.workoutEntity;
    private static final QWorkoutExerciseEntity WORKOUT_EXERCISE = QWorkoutExerciseEntity.workoutExerciseEntity;
    private static final QWorkoutExerciseSetEntity EXERCISE_SET = QWorkoutExerciseSetEntity.workoutExerciseSetEntity;

    private static final NumberExpression<Long> WORKOUT_COUNT = WORKOUT.count();
    private static final NumberExpression<Long> TOTAL_ACTIVE_DURATION = WORKOUT.activeDuration.sumLong();
    private static final NumberExpression<Long> SET_COUNT = EXERCISE_SET.count();
    private static final NumberExpression<Long> TOTAL_REPS = EXERCISE_SET.reps.sumLong();
    private static final NumberExpression<BigDecimal> VOLUME =
            EXERCISE_SET.weight.multiply(EXERCISE_SET.reps).sumBigDecimal();

    private final JPAQueryFactory queryFactory;

    public WorkoutTotal findTotalByUserIdInPeriod(UUID userId, StatsPeriod period) {
        Tuple row = queryFactory
                .select(WORKOUT_COUNT, TOTAL_ACTIVE_DURATION)
                .from(WORKOUT)
                .where(WORKOUT.userId.eq(userId), startedIn(period))
                .fetchOne();

        return new WorkoutTotal(intOf(row.get(WORKOUT_COUNT)), intOf(row.get(TOTAL_ACTIVE_DURATION)));
    }

    public List<ExerciseVolume> findExerciseVolumesByUserIdInPeriod(UUID userId, StatsPeriod period) {
        return queryFactory
                .select(EXERCISE_SET.exerciseId, SET_COUNT, TOTAL_REPS, VOLUME)
                .from(EXERCISE_SET)
                .join(WORKOUT_EXERCISE).on(WORKOUT_EXERCISE.id.eq(EXERCISE_SET.workoutExerciseId))
                .join(WORKOUT).on(WORKOUT.id.eq(WORKOUT_EXERCISE.workoutId))
                .where(WORKOUT.userId.eq(userId), startedIn(period))
                .groupBy(EXERCISE_SET.exerciseId)
                .fetch().stream()
                .map(this::toExerciseVolume)
                .toList();
    }

    private ExerciseVolume toExerciseVolume(Tuple row) {
        return new ExerciseVolume(
                row.get(EXERCISE_SET.exerciseId),
                intOf(row.get(SET_COUNT)),
                intOf(row.get(TOTAL_REPS)),
                volumeOf(row.get(VOLUME)));
    }

    private BooleanExpression startedIn(StatsPeriod period) {
        return WORKOUT.startedAt.goe(period.startInclusive())
                .and(WORKOUT.startedAt.lt(period.endExclusive()));
    }

    private int intOf(Number value) {
        return value == null ? 0 : value.intValue();
    }

    private BigDecimal volumeOf(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
