package com.fitset.ranking.dao;

import static com.fitset.workout.domain.QWorkout.workout;
import static com.fitset.workout.domain.QWorkoutExercise.workoutExercise;
import static com.fitset.workout.domain.QWorkoutExerciseSet.workoutExerciseSet;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.ranking.domain.RankingAudience;
import com.fitset.ranking.domain.RankingWindow;
import com.fitset.ranking.domain.UserVolume;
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
public class WorkoutVolumeRankingDao {

    private static final NumberExpression<BigDecimal> VOLUME =
            workoutExerciseSet.weight.multiply(workoutExerciseSet.reps).sumBigDecimal();

    private final JPAQueryFactory queryFactory;

    public PaginationResponse<UserVolume> findPage(
            RankingWindow window,
            RankingAudience audience,
            PageQuery pageQuery
    ) {
        List<Tuple> rows = queryFactory
                .select(workout.userId, VOLUME)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .groupBy(workout.userId)
                .orderBy(VOLUME.desc(), workout.userId.asc())
                .offset((long) pageQuery.page() * pageQuery.limit())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new PaginationResponse<>(
                rows.stream().limit(pageQuery.limit()).map(this::toUserVolume).toList(),
                rows.size() > pageQuery.limit());
    }

    public BigDecimal findVolumeOwnedBy(UUID userId, RankingWindow window) {
        return queryFactory
                .select(VOLUME)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(workout.userId.eq(userId), startedIn(window), workout.deletedAt.isNull(), weighted())
                .fetchOne();
    }

    public int countParticipants(RankingWindow window, RankingAudience audience) {
        Long count = queryFactory
                .select(workout.userId.countDistinct())
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .fetchOne();

        return count == null ? 0 : count.intValue();
    }

    public int countAhead(UUID userId, BigDecimal volume, RankingWindow window, RankingAudience audience) {
        return queryFactory
                .select(workout.userId)
                .from(workoutExerciseSet)
                .join(workoutExercise).on(workoutExercise.id.eq(workoutExerciseSet.workoutExercise.id))
                .join(workout).on(workout.id.eq(workoutExercise.workout.id))
                .where(startedIn(window), workout.deletedAt.isNull(), weighted(), within(audience))
                .groupBy(workout.userId)
                .having(VOLUME.gt(volume).or(VOLUME.eq(volume).and(workout.userId.lt(userId))))
                .fetch()
                .size();
    }

    private UserVolume toUserVolume(Tuple row) {
        return new UserVolume(row.get(workout.userId), row.get(VOLUME));
    }

    private BooleanExpression startedIn(RankingWindow window) {
        return workout.startedAt.goe(window.startInclusive())
                .and(workout.startedAt.lt(window.endExclusive()));
    }

    private BooleanExpression within(RankingAudience audience) {
        return audience.restricted() ? workout.userId.in(audience.userIds()) : null;
    }

    private BooleanExpression weighted() {
        return workoutExerciseSet.weight.isNotNull().and(workoutExerciseSet.reps.isNotNull());
    }
}
