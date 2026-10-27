package com.fitset.core.domain.workout.repository;

import static com.fitset.core.domain.workout.QWorkout.workout;
import static com.fitset.core.domain.workout.QWorkoutExercise.workoutExercise;
import static com.fitset.core.domain.workout.QWorkoutExerciseSet.workoutExerciseSet;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutExerciseSet;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WorkoutQueryDslRepository {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final JPAQueryFactory queryFactory;

    public Slice<Workout> findPage(
            UUID userId,
            YearMonth month,
            UUID routineId,
            Instant updatedSince,
            PageQuery pageQuery
    ) {
        BooleanExpression changedSince = updatedSince == null
                ? workout.deletedAt.isNull()
                : workout.updatedAt.gt(updatedSince);
        BooleanExpression ofRoutine = routineId == null ? null : workout.routineId.eq(routineId);
        BooleanExpression startedInMonth = month == null ? null
                : workout.startedAt.goe(month.atDay(1).atStartOfDay(KST).toInstant())
                        .and(workout.startedAt.lt(month.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant()));
        List<Workout> rows = queryFactory
                .selectFrom(workout)
                .where(workout.userId.eq(userId), changedSince, startedInMonth, ofRoutine)
                .orderBy(updatedSince == null
                        ? new OrderSpecifier[] {workout.startedAt.desc(), workout.id.desc()}
                        : new OrderSpecifier[] {workout.updatedAt.asc(), workout.id.asc()})
                .offset(pageQuery.offset())
                .limit(pageQuery.limit() + 1L)
                .fetch();

        return new SliceImpl<>(
                rows.stream().limit(pageQuery.limit()).toList(),
                pageQuery.toPageRequest(),
                rows.size() > pageQuery.limit());
    }

    public List<WorkoutExerciseSet> findBestSets(UUID userId, Collection<Exercise> exercises) {
        List<WorkoutExerciseSet> bestSets = new ArrayList<>();
        for (Exercise target : exercises) {
            BooleanExpression recorded = switch (target.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.gt(BigDecimal.ZERO);
                case REPS_ONLY -> workoutExerciseSet.reps.gt(0);
                case DURATION -> workoutExerciseSet.duration.gt(0);
            };
            OrderSpecifier<?> bestFirst = switch (target.getExerciseType()) {
                case WEIGHT_AND_REPS -> workoutExerciseSet.oneRepMax.desc();
                case REPS_ONLY -> workoutExerciseSet.reps.desc();
                case DURATION -> workoutExerciseSet.duration.desc();
            };
            WorkoutExerciseSet best = queryFactory
                    .selectFrom(workoutExerciseSet)
                    .join(workoutExerciseSet.workoutExercise, workoutExercise)
                    .join(workoutExercise.workout, workout)
                    .where(workoutExerciseSet.userId.eq(userId),
                            workoutExerciseSet.exerciseId.eq(target.getId()),
                            workout.deletedAt.isNull(),
                            recorded)
                    .orderBy(bestFirst, workoutExerciseSet.createdAt.asc(), workoutExerciseSet.id.asc())
                    .fetchFirst();
            if (best != null) {
                bestSets.add(best);
            }
        }

        return bestSets;
    }
}
